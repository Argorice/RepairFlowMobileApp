package com.argorice.repairflow.data.files

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.data.network.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlin.math.max

data class PickedFile(val uri: Uri, val name: String, val mime: String, val size: Long) {
    val isImage: Boolean get() = mime.startsWith("image/")
}

/** Everything that touches files: camera targets, picker metadata, upload bodies, opening downloads. */
class FileHelper(private val context: Context, private val client: ApiClient) {

    private val authority = "${context.packageName}.files"

    fun newCameraUri(): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "photo-${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, authority, file)
    }

    fun describe(uri: Uri): PickedFile {
        var name: String? = null
        var size = -1L
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex >= 0) name = cursor.getString(nameIndex)
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) size = cursor.getLong(sizeIndex)
                    }
                }
        }
        val mime = context.contentResolver.getType(uri) ?: mimeFromName(name.orEmpty())
        return PickedFile(uri, name ?: "file-${System.currentTimeMillis()}", mime, size)
    }

    /**
     * Builds the multipart body. The server takes JPG, PNG, WebP, HEIC and PDF up to 10 MB;
     * anything else that is an image, or an image that is too big, is re-encoded as JPEG.
     *
     * Non-images are never pulled into memory beyond the limit: the size from the picker is
     * checked first, and the read itself stops one byte past 10 MB in case the size was unknown.
     */
    suspend fun toPart(file: PickedFile): MultipartBody.Part = withContext(Dispatchers.IO) {
        if (!file.isImage && file.size > MAX_BYTES) throw FileTooLargeException(file.name)

        val bytes = context.contentResolver.openInputStream(file.uri)?.use { input ->
            if (file.isImage) input.readBytes() else input.readAtMost(MAX_BYTES + 1)
        } ?: throw IOException("Can't read ${file.name}")

        val needsJpeg = file.isImage && (file.mime !in UPLOADABLE || bytes.size > MAX_BYTES)
        val data = if (needsJpeg) toJpeg(bytes) else bytes
        val mime = if (needsJpeg) "image/jpeg" else file.mime
        val name = withExtension(file.name, mime)

        if (data.size > MAX_BYTES) throw FileTooLargeException(file.name)

        MultipartBody.Part.createFormData("file", name, data.toRequestBody(mime.toMediaTypeOrNull()))
    }

    /** Downloads into the cache once, then hands the file to whatever viewer the phone has. */
    suspend fun open(attachment: AttachmentDto): Boolean = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val safeName = attachment.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(dir, "${attachment.id.take(8)}-$safeName")

        // Only a finished download ever gets the real name: a dropped connection leaves a .part
        // file behind, which the next attempt overwrites instead of opening a truncated document.
        if (!target.exists()) {
            val partial = File(dir, target.name + ".part")
            val request = Request.Builder().url(client.baseUrl + attachment.url).build()
            val ok = runCatching {
                client.http.newCall(request).execute().use { response ->
                    val body = response.body
                    if (!response.isSuccessful || body == null) {
                        false
                    } else {
                        body.byteStream().use { input -> partial.outputStream().use { input.copyTo(it) } }
                        partial.renameTo(target)
                    }
                }
            }.getOrDefault(false)
            if (!ok) {
                partial.delete()
                return@withContext false
            }
        }

        val uri = FileProvider.getUriForFile(context, authority, target)
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, attachment.contentType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(view, attachment.fileName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        withContext(Dispatchers.Main) {
            try {
                context.startActivity(chooser)
                true
            } catch (e: ActivityNotFoundException) {
                false
            }
        }
    }

    private fun toJpeg(bytes: ByteArray): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE) sample *= 2

        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: throw IOException("Unsupported image")

        val rotation = runCatching {
            when (ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val upright = if (rotation == 0f) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(rotation) }, true)
        }

        return ByteArrayOutputStream().use { out ->
            upright.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    private fun withExtension(name: String, mime: String): String {
        val ext = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/heic" -> "heic"
            "application/pdf" -> "pdf"
            else -> return name
        }
        val base = name.substringBeforeLast('.', name)
        val current = name.substringAfterLast('.', "").lowercase()
        val accepted = if (ext == "jpg") setOf("jpg", "jpeg") else setOf(ext)
        return if (current in accepted) name else "$base.$ext"
    }

    private fun mimeFromName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "heic" -> "image/heic"
        "pdf" -> "application/pdf"
        else -> "application/octet-stream"
    }

    companion object {
        const val MAX_BYTES = 10 * 1024 * 1024
        private const val MAX_SIDE = 2560
        private val UPLOADABLE = setOf("image/jpeg", "image/png", "image/webp", "image/heic", "application/pdf")
    }
}

class FileTooLargeException(val fileName: String) : IOException("$fileName is too large")

/** Reads up to [limit] bytes and stops: enough to tell "fits" from "too big" without loading the rest. */
private fun InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
