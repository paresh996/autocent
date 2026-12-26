package com.example

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.*
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/**
 * First-party reverse proxy and async server-side event sender for self-hosted Umami.
 *
 * Proxy routes make tracker/recorder scripts and collection requests first-party on
 * the app's own domain (avoiding subdomain adblockers) while forwarding the visitor's
 * real IP (`CF-Connecting-IP` / `X-Forwarded-For`), `User-Agent`, and `Accept-Language`.
 */
object UmamiProxy {
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()

    private val asyncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private data class CachedScript(val body: ByteArray, val contentType: String, val expiresAtMs: Long)
    private val scriptCache = ConcurrentHashMap<String, CachedScript>()
    private const val SCRIPT_CACHE_TTL_MS = 10 * 60 * 1000L
    private const val PROXY_TIMEOUT_SECONDS = 5L
    private const val MAX_PAYLOAD_BYTES = 5 * 1024 * 1024 // 5 MB (for rrweb replay chunks)

    private fun isEnabled(application: Application): Boolean {
        val configFlag = application.environment.config.propertyOrNull("umami.enabled")?.getString()
        if (configFlag != null) {
            return configFlag.equals("true", ignoreCase = true) || configFlag == "1"
        }
        return UmamiConfig.envEnabled
    }

    private fun resolveClientIp(call: ApplicationCall): String? {
        val cfIp = call.request.headers["CF-Connecting-IP"]?.trim()?.takeIf { it.isNotEmpty() }
        if (cfIp != null) return cfIp
        val xff = call.request.headers["X-Forwarded-For"]
            ?.split(',')
            ?.firstOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        if (xff != null) return xff
        return call.request.origin.remoteHost.takeIf { it.isNotBlank() }
    }

    private fun resolvePrimaryLanguage(call: ApplicationCall): String? =
        call.request.headers[HttpHeaders.AcceptLanguage]
            ?.split(',')
            ?.firstOrNull()
            ?.substringBefore(';')
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun resolveUpstreamPath(endpointKey: String): String? = when (endpointKey.lowercase()) {
        "event", "send" -> UmamiConfig.collectEndpoint
        "record" -> UmamiConfig.recordEndpoint
        "batch" -> "/api/batch"
        "error" -> "/api/error"
        else -> null
    }

    fun Application.configureUmamiProxy() {
        routing {
            get("/m.js") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@get
                }
                proxyScript(call, UmamiConfig.scriptName, fallbackScriptName = "script.js")
            }
            get("/r.js") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@get
                }
                proxyScript(call, UmamiConfig.recorderScriptName)
            }

            // recorder.js fetches its config via GET /api/websites/{id}/recorder.
            get("/m/api/websites/{id}/recorder") {
                handleRecorderConfig(call)
            }
            get("/api/websites/{id}/recorder") {
                handleRecorderConfig(call)
            }

            // Primary proxied collection routes (targeted by data-host-url="{SITE_ORIGIN}/m").
            post("/m/api/{endpoint}") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@post
                }
                val endpointKey = call.parameters["endpoint"].orEmpty()
                val upstreamPath = resolveUpstreamPath(endpointKey)
                if (upstreamPath == null) {
                    call.respond(HttpStatusCode.NotFound)
                    return@post
                }
                proxyCollect(call, upstreamPath)
            }

            // Safety-net origin routes in case a tracker/recorder build resolves relative to origin.
            post("/api/event") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@post
                }
                proxyCollect(call, UmamiConfig.collectEndpoint)
            }
            post("/api/record") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@post
                }
                proxyCollect(call, UmamiConfig.recordEndpoint)
            }
            post("/api/batch") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@post
                }
                proxyCollect(call, "/api/batch")
            }
            post("/api/error") {
                if (!isEnabled(application)) {
                    call.respond(HttpStatusCode.NoContent)
                    return@post
                }
                proxyCollect(call, "/api/error")
            }
        }
    }

    private suspend fun fetchScriptBytes(scriptName: String): HttpResponse<ByteArray>? {
        val targetUri = URI.create("${UmamiConfig.baseUrl}/$scriptName")
        return withContext(Dispatchers.IO) {
            runCatching {
                val request = HttpRequest.newBuilder(targetUri)
                    .timeout(Duration.ofSeconds(PROXY_TIMEOUT_SECONDS))
                    .header("Accept", "application/javascript, */*;q=0.1")
                    .GET()
                    .build()
                httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
            }.getOrNull()
        }
    }

    private suspend fun proxyScript(
        call: ApplicationCall,
        scriptName: String,
        fallbackScriptName: String? = null,
    ) {
        val now = System.currentTimeMillis()
        val cached = scriptCache[scriptName]
        if (cached != null && cached.expiresAtMs > now) {
            call.response.header(HttpHeaders.CacheControl, "public, max-age=600")
            call.respondBytes(cached.body, ContentType.parse(cached.contentType), HttpStatusCode.OK)
            return
        }

        val logger = call.application.log
        var fetched = fetchScriptBytes(scriptName)
        var ok = fetched != null && fetched.statusCode() in 200..299 && fetched.body().isNotEmpty()

        if (!ok && fallbackScriptName != null && fallbackScriptName != scriptName) {
            logger.warn(
                "Umami script '{}' returned HTTP {} (bytes={}); falling back to '{}'",
                scriptName,
                fetched?.statusCode() ?: "error",
                fetched?.body()?.size ?: 0,
                fallbackScriptName,
            )
            fetched = fetchScriptBytes(fallbackScriptName)
            ok = fetched != null && fetched.statusCode() in 200..299 && fetched.body().isNotEmpty()
        }

        if (ok && fetched != null) {
            val rawCt = fetched.headers().firstValue("Content-Type")
                .orElse("application/javascript; charset=utf-8")
            val contentType = runCatching { ContentType.parse(rawCt) }
                .getOrElse { ContentType.Application.JavaScript }
            scriptCache[scriptName] = CachedScript(fetched.body(), contentType.toString(), now + SCRIPT_CACHE_TTL_MS)
            call.response.header(HttpHeaders.CacheControl, "public, max-age=600")
            call.respondBytes(fetched.body(), contentType, HttpStatusCode.OK)
        } else if (cached != null) {
            // Serve stale cache rather than breaking page analytics on a transient hiccup.
            call.response.header(HttpHeaders.CacheControl, "public, max-age=60")
            call.respondBytes(cached.body, ContentType.parse(cached.contentType), HttpStatusCode.OK)
        } else {
            logger.warn(
                "Failed to fetch Umami script '{}' (fallback='{}'): HTTP {} (bytes={})",
                scriptName,
                fallbackScriptName ?: "none",
                fetched?.statusCode() ?: "error",
                fetched?.body()?.size ?: 0,
            )
            call.respond(HttpStatusCode.BadGateway, "// umami script unavailable")
        }
    }

    private suspend fun handleRecorderConfig(call: ApplicationCall) {
        if (!isEnabled(call.application)) {
            call.respond(HttpStatusCode.NoContent)
            return
        }
        val id = call.parameters["id"].orEmpty()
        // Strict allowlist: only proxy config for this site's configured websiteId.
        if (id != UmamiConfig.websiteId) {
            call.respond(HttpStatusCode.NotFound)
            return
        }
        val targetUri = URI.create("${UmamiConfig.baseUrl}/api/websites/$id/recorder")
        val userAgent = call.request.headers[HttpHeaders.UserAgent]
        val acceptLang = call.request.headers[HttpHeaders.AcceptLanguage]
        val upstreamResp = withContext(Dispatchers.IO) {
            runCatching {
                val builder = HttpRequest.newBuilder(targetUri)
                    .timeout(Duration.ofSeconds(PROXY_TIMEOUT_SECONDS))
                    .GET()
                if (!userAgent.isNullOrBlank()) builder.header("User-Agent", userAgent)
                if (!acceptLang.isNullOrBlank()) builder.header("Accept-Language", acceptLang)
                httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray())
            }.getOrNull()
        }
        if (upstreamResp == null) {
            call.respond(HttpStatusCode.BadGateway)
            return
        }
        val respContentType = upstreamResp.headers().firstValue("Content-Type")
            .orElse("application/json; charset=utf-8")
        call.respondBytes(
            bytes = upstreamResp.body(),
            contentType = ContentType.parse(respContentType),
            status = HttpStatusCode.fromValue(upstreamResp.statusCode()),
        )
    }

    private suspend fun proxyCollect(call: ApplicationCall, upstreamPath: String) {
        val bodyBytes = try {
            val raw = call.receive<ByteArray>()
            if (raw.size > MAX_PAYLOAD_BYTES) {
                call.respond(HttpStatusCode.PayloadTooLarge)
                return
            }
            raw
        } catch (e: Exception) {
            call.respond(HttpStatusCode.BadRequest)
            return
        }

        val targetUri = URI.create("${UmamiConfig.baseUrl}$upstreamPath")
        val contentType = call.request.headers[HttpHeaders.ContentType] ?: "application/json"
        val userAgent = call.request.headers[HttpHeaders.UserAgent]
        val acceptLang = call.request.headers[HttpHeaders.AcceptLanguage]
        val clientIp = resolveClientIp(call)
        val umamiCache = call.request.headers["x-umami-cache"]
        val origin = call.request.headers[HttpHeaders.Origin]
        val referer = call.request.headers[HttpHeaders.Referrer]

        val upstreamResp = withContext(Dispatchers.IO) {
            runCatching {
                val builder = HttpRequest.newBuilder(targetUri)
                    .timeout(Duration.ofSeconds(PROXY_TIMEOUT_SECONDS))
                    .header("Content-Type", contentType)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes))
                if (!userAgent.isNullOrBlank()) builder.header("User-Agent", userAgent)
                if (!acceptLang.isNullOrBlank()) builder.header("Accept-Language", acceptLang)
                // Do NOT forward CF-Connecting-IP to a Cloudflare-proxied upstream:
                // Cloudflare rejects client-supplied CF-Connecting-IP with HTTP 403 (error code 1000).
                if (!clientIp.isNullOrBlank()) {
                    builder.header("X-Forwarded-For", clientIp)
                }
                if (!umamiCache.isNullOrBlank()) builder.header("x-umami-cache", umamiCache)
                if (!origin.isNullOrBlank()) builder.header("Origin", origin)
                if (!referer.isNullOrBlank()) builder.header("Referer", referer)
                httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray())
            }.getOrNull()
        }

        if (upstreamResp == null) {
            call.respond(HttpStatusCode.BadGateway)
            return
        }

        val respContentType = upstreamResp.headers().firstValue("Content-Type")
            .orElse("application/json; charset=utf-8")
        call.respondBytes(
            bytes = upstreamResp.body(),
            contentType = ContentType.parse(respContentType),
            status = HttpStatusCode.fromValue(upstreamResp.statusCode()),
        )
    }

    /**
     * Fires an asynchronous, non-blocking event directly to Umami's collect endpoint.
     * Used as the single source of truth for server-handled actions (`/htmx/parse`,
     * `/htmx/parse-email`, `/api/report`) so ad-blocked visitors are counted without
     * double-counting non-ad-blocked visitors.
     */
    fun trackServerEvent(
        call: ApplicationCall,
        eventName: String,
        urlPath: String,
        data: JsonObject = buildJsonObject {},
    ) {
        if (!isEnabled(call.application)) return

        val siteHost = URI.create(com.example.ui.BrandConfig.SITE_ORIGIN).host
            ?: call.request.host()
        val userAgent = call.request.headers[HttpHeaders.UserAgent]
        val acceptLang = call.request.headers[HttpHeaders.AcceptLanguage]
        val primaryLang = resolvePrimaryLanguage(call) ?: "en"
        val referrer = call.request.headers[HttpHeaders.Referrer].orEmpty()
        val clientIp = resolveClientIp(call)
        val logger = call.application.log

        val payloadJson = buildJsonObject {
            put("type", "event")
            put("payload", buildJsonObject {
                put("website", UmamiConfig.websiteId)
                put("hostname", siteHost)
                put("language", primaryLang)
                put("referrer", referrer)
                put("url", urlPath)
                put("name", eventName)
                if (data.isNotEmpty()) {
                    put("data", data)
                }
            })
        }.toString()

        asyncScope.launch {
            runCatching {
                val targetUri = URI.create("${UmamiConfig.baseUrl}${UmamiConfig.collectEndpoint}")
                val builder = HttpRequest.newBuilder(targetUri)
                    .timeout(Duration.ofSeconds(PROXY_TIMEOUT_SECONDS))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payloadJson))
                if (!userAgent.isNullOrBlank()) builder.header("User-Agent", userAgent)
                if (!acceptLang.isNullOrBlank()) builder.header("Accept-Language", acceptLang)
                // Do NOT forward CF-Connecting-IP to a Cloudflare-proxied upstream (causes HTTP 403 error code 1000).
                if (!clientIp.isNullOrBlank()) {
                    builder.header("X-Forwarded-For", clientIp)
                }
                val resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding())
                if (resp.statusCode() !in 200..299) {
                    logger.debug("Umami server event '{}' returned HTTP {}", eventName, resp.statusCode())
                }
            }.onFailure { e ->
                logger.debug("Umami server event '{}' failed: {}", eventName, e.message)
            }
        }
    }
}
