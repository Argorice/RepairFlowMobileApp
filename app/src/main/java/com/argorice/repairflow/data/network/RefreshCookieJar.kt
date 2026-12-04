package com.argorice.repairflow.data.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

/**
 * The API hands out the refresh token as an httpOnly cookie scoped to /api/auth.
 * A native client has no browser cookie store, so this jar keeps exactly that one cookie,
 * encrypted, and sends it back only to the auth endpoints.
 */
class RefreshCookieJar(private val store: SecureStore) : CookieJar {

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.filter { it.name == COOKIE_NAME }.forEach { cookie ->
            if (cookie.value.isEmpty() || cookie.expiresAt <= System.currentTimeMillis()) {
                store.remove(KEY)
            } else {
                store.put(KEY, "${cookie.expiresAt}|${cookie.value}")
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!url.encodedPath.startsWith("/api/auth")) return emptyList()
        val (expiresAt, value) = read() ?: return emptyList()

        val cookie = Cookie.Builder()
            .name(COOKIE_NAME)
            .value(value)
            .domain(url.host)
            .path("/api/auth")
            .expiresAt(expiresAt)
            .secure()
            .httpOnly()
            .build()

        return listOf(cookie)
    }

    fun hasToken(): Boolean = read() != null

    fun clear() = store.remove(KEY)

    private fun read(): Pair<Long, String>? {
        val raw = store.get(KEY) ?: return null
        val separator = raw.indexOf('|')
        if (separator <= 0) return null

        val expiresAt = raw.substring(0, separator).toLongOrNull() ?: return null
        val value = raw.substring(separator + 1)

        if (value.isEmpty() || expiresAt <= System.currentTimeMillis()) {
            store.remove(KEY)
            return null
        }
        return expiresAt to value
    }

    private companion object {
        const val COOKIE_NAME = "rf_refresh"
        const val KEY = "refresh_cookie"
    }
}
