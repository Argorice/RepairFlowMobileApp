package com.argorice.repairflow.core

import com.argorice.repairflow.R
import com.argorice.repairflow.data.model.ProblemDetails
import com.argorice.repairflow.data.network.AppJson
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>

    data class Err(val error: UiText, val code: Int? = null) : Outcome<Nothing>
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Ok -> Outcome.Ok(transform(value))
    is Outcome.Err -> this
}

/** Runs an API call and turns every failure into a message the user can read. */
suspend fun <T> apiCall(block: suspend () -> T): Outcome<T> = try {
    Outcome.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: HttpException) {
    Outcome.Err(problemText(e), e.code())
} catch (e: SocketTimeoutException) {
    Outcome.Err(UiText.Res(R.string.error_timeout))
} catch (e: IOException) {
    Outcome.Err(UiText.Res(R.string.error_network))
} catch (e: SerializationException) {
    Outcome.Err(UiText.Res(R.string.error_unknown))
}

/** The server answers with RFC 7807 ProblemDetails in the request's language; prefer its own words. */
fun problemText(e: HttpException): UiText {
    val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
    val problem = body
        ?.takeIf { it.isNotBlank() }
        ?.let { runCatching { AppJson.decodeFromString(ProblemDetails.serializer(), it) }.getOrNull() }

    val fieldError = problem?.errors?.values?.firstOrNull()?.firstOrNull()
    val text = fieldError ?: problem?.detail ?: problem?.title
    if (!text.isNullOrBlank() && e.code() < 500) return UiText.Plain(text)

    return UiText.Res(
        when (e.code()) {
            400, 422 -> R.string.error_bad_request
            401 -> R.string.error_unauthorized
            403 -> R.string.error_forbidden
            404 -> R.string.error_not_found
            409 -> R.string.error_conflict
            413 -> R.string.error_too_large
            else -> R.string.error_unknown
        },
    )
}
