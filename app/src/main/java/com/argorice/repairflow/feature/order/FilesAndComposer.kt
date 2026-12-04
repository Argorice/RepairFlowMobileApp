package com.argorice.repairflow.feature.order

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.argorice.repairflow.LocalAppContainer
import com.argorice.repairflow.R
import com.argorice.repairflow.core.fileSize
import com.argorice.repairflow.data.files.PickedFile
import com.argorice.repairflow.data.model.AttachmentDto
import com.argorice.repairflow.ui.components.EmptyState
import com.argorice.repairflow.ui.components.SkeletonBlock
import com.argorice.repairflow.ui.components.readable
import com.argorice.repairflow.ui.shell.LocalScreenInsets
import com.argorice.repairflow.ui.theme.Rf

// region Files

fun LazyListScope.filesSection(
    files: List<AttachmentDto>?,
    uploading: Boolean,
    openingId: String?,
    canUpload: Boolean,
    onOpen: (AttachmentDto) -> Unit,
    onUpload: (List<PickedFile>) -> Unit,
) {
    if (canUpload) {
        item(key = "files-upload") { UploadBar(uploading = uploading, onUpload = onUpload) }
    }

    if (files == null) {
        item(key = "files-loading") {
            Row(Modifier.readable(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { SkeletonBlock(Modifier.weight(1f).aspectRatio(1f), RoundedCornerShape(16.dp)) }
            }
        }
        return
    }

    if (files.isEmpty()) {
        item(key = "files-empty") {
            EmptyState(
                icon = Icons.Rounded.Photo,
                title = stringResource(R.string.files_empty_title),
                text = stringResource(R.string.files_empty_text),
            )
        }
        return
    }

    files.chunked(3).forEachIndexed { index, row ->
        item(key = "files-row-$index-${row.first().id}") {
            Row(Modifier.readable(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { file ->
                    FileTile(file, opening = file.id == openingId, onClick = { onOpen(file) }, modifier = Modifier.weight(1f))
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun UploadBar(uploading: Boolean, onUpload: (List<PickedFile>) -> Unit) {
    val container = LocalAppContainer.current
    val c = Rf.colors
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        val uri = cameraUri
        if (taken && uri != null) onUpload(listOf(container.files.describe(uri)))
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        onUpload(uris.map { container.files.describe(it) })
    }
    val document = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onUpload(listOf(container.files.describe(uri)))
    }

    Column(Modifier.readable()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            UploadButton(Icons.Rounded.PhotoCamera, stringResource(R.string.files_camera), enabled = !uploading, modifier = Modifier.weight(1f)) {
                val uri = container.files.newCameraUri()
                cameraUri = uri
                camera.launch(uri)
            }
            UploadButton(Icons.Rounded.PhotoLibrary, stringResource(R.string.files_gallery), enabled = !uploading, modifier = Modifier.weight(1f)) {
                gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }
            UploadButton(Icons.Rounded.AttachFile, stringResource(R.string.files_document), enabled = !uploading, modifier = Modifier.weight(1f)) {
                document.launch(arrayOf("application/pdf"))
            }
        }
        Spacer(Modifier.padding(top = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(visible = uploading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = c.accent)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.files_uploading), style = MaterialTheme.typography.labelMedium, color = c.accentInk)
                    Spacer(Modifier.width(10.dp))
                }
            }
            Text(stringResource(R.string.files_limits), style = MaterialTheme.typography.bodySmall, color = c.ink3)
        }
    }
}

@Composable
private fun UploadButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = Rf.colors
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(c.surface)
            .border(1.dp, c.line, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) c.accentInk else c.ink3)
        Spacer(Modifier.padding(top = 6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.ink2, maxLines = 1)
    }
}

@Composable
private fun FileTile(file: AttachmentDto, opening: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalAppContainer.current
    val c = Rf.colors
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(c.surface2)
            .border(1.dp, c.line, shape)
            .clickable(onClick = onClick),
    ) {
        if (file.isImage) {
            AsyncImage(
                model = container.client.baseUrl + file.url,
                contentDescription = file.fileName,
                imageLoader = container.imageLoader,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = c.danger.solid, modifier = Modifier.size(34.dp))
                Spacer(Modifier.padding(top = 6.dp))
                Text(
                    file.fileName,
                    style = MaterialTheme.typography.labelSmall,
                    color = c.ink2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(fileSize(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = c.ink3)
            }
        }
        if (opening) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp, color = Color.White)
            }
        }
    }
}

// endregion

// region Composer

/** Message input pinned above the keyboard. Staff can flip it into an internal note. */
@Composable
fun Composer(staff: Boolean, sending: Boolean, onSend: (String, Boolean, () -> Unit) -> Unit) {
    val c = Rf.colors
    var text by rememberSaveable { mutableStateOf("") }
    var internal by rememberSaveable { mutableStateOf(false) }
    val insets = LocalScreenInsets.current.only(WindowInsetsSides.Bottom).union(WindowInsets.ime)

    Column(Modifier.background(c.surface).windowInsetsPadding(insets)) {
        HorizontalDivider(color = c.line)
        AnimatedVisibility(visible = internal) {
            Row(
                Modifier.fillMaxWidth().background(c.warn.soft).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.warn.ink, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.comments_internal_hint), style = MaterialTheme.typography.bodySmall, color = c.warn.ink)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (staff) {
                IconButton(onClick = { internal = !internal }) {
                    Icon(
                        if (internal) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = stringResource(R.string.comments_internal_toggle),
                        tint = if (internal) c.warn.ink else c.ink3,
                    )
                }
            }
            val shape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(shape)
                    .background(if (internal) c.warn.soft else c.surface2)
                    .border(1.dp, if (internal) c.warn.line else c.line, shape)
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (text.isEmpty()) {
                    Text(
                        stringResource(if (internal) R.string.comments_placeholder_internal else R.string.comments_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.ink3,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.ink),
                    cursorBrush = SolidColor(c.accent),
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { onSend(text, internal) { text = "" } },
                enabled = text.isNotBlank() && !sending,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (internal) c.warn.solid else c.accent,
                    contentColor = c.onAccent,
                    disabledContainerColor = c.surface3,
                    disabledContentColor = c.ink3,
                ),
                modifier = Modifier.size(44.dp),
            ) {
                if (sending) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = c.onAccent)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.cd_send))
                }
            }
        }
    }
}

// endregion
