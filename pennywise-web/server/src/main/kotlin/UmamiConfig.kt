package com.example

/**
 * Runtime configuration for self-hosted Umami (v3.5+).
 *
 * All values default to the production instance and can be overridden via
 * environment variables (or disabled in tests via `umami.enabled = false`).
 */
object UmamiConfig {
    val baseUrl: String = (System.getenv("UMAMI_BASE_URL")
        ?.takeIf { it.isNotBlank() }
        ?: "https://umami.paresh.is-cool.dev").trimEnd('/')

    val websiteId: String = System.getenv("UMAMI_WEBSITE_ID")
        ?.takeIf { it.isNotBlank() }
        ?: "c3542d12-71d0-47a0-a9a4-7dbe1428f318"

    // Default to script.js (metrics.js can return HTTP 204 behind Cloudflare);
    // UmamiProxy also falls back to script.js automatically if a custom name fails.
    val scriptName: String = (System.getenv("UMAMI_SCRIPT_NAME")
        ?.takeIf { it.isNotBlank() }
        ?: "script.js").trimStart('/')

    val recorderScriptName: String = (System.getenv("UMAMI_RECORDER_SCRIPT_NAME")
        ?.takeIf { it.isNotBlank() }
        ?: "recorder.js").trimStart('/')

    val collectEndpoint: String = ensureLeadingSlash(
        System.getenv("UMAMI_COLLECT_ENDPOINT")?.takeIf { it.isNotBlank() } ?: "/api/event"
    )

    val recordEndpoint: String = ensureLeadingSlash(
        System.getenv("UMAMI_RECORD_ENDPOINT")?.takeIf { it.isNotBlank() } ?: "/api/record"
    )

    val envEnabled: Boolean = System.getenv("UMAMI_ENABLED")
        ?.trim()
        ?.lowercase()
        ?.let { it != "false" && it != "0" && it != "off" }
        ?: true

    private fun ensureLeadingSlash(path: String): String =
        if (path.startsWith("/")) path else "/$path"
}
