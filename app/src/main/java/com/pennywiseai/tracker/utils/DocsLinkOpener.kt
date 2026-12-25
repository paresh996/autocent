package com.pennywiseai.tracker.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Opens an Autocent documentation page by checking whether the hosted web page responds
 * within a short timeout, falling back to the corresponding GitHub Markdown URL if unreachable.
 */
object DocsLinkOpener {
    private const val TIMEOUT_MS = 2_500

    fun openWithFallback(
        context: Context,
        scope: CoroutineScope,
        webUrl: String,
        githubUrl: String
    ) {
        scope.launch {
            val reachable = withContext(Dispatchers.IO) {
                isUrlReachable(webUrl)
            }
            val targetUrl = if (reachable) appendUtm(webUrl) else githubUrl
            openInBrowser(context, targetUrl)
        }
    }

    internal fun appendUtm(url: String): String {
        if (url.contains("utm_source=")) return url
        val separator = if (url.contains("?")) "&" else "?"
        return "${url}${separator}utm_source=android_app&utm_medium=in_app&utm_campaign=docs"
    }

    internal fun isUrlReachable(urlString: String, timeoutMs: Int = TIMEOUT_MS): Boolean {
        val headCode = probe(urlString, "HEAD", timeoutMs)
        if (headCode != null && headCode in 200..399) return true
        if (headCode == HttpURLConnection.HTTP_BAD_METHOD) {
            val getCode = probe(urlString, "GET", timeoutMs)
            return getCode != null && getCode in 200..399
        }
        return false
    }

    private fun probe(urlString: String, method: String, timeoutMs: Int): Int? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                useCaches = false
            }
            connection.responseCode
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun openInBrowser(context: Context, url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
