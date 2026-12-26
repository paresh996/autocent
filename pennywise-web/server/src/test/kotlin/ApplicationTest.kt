package com.example

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.config.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {

    private fun testConfig() = MapApplicationConfig(
        "postgres.url" to "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "postgres.user" to "root",
        "postgres.password" to "",
        "umami.enabled" to "false"
    )

    @Test
    fun testRoot() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        val response = client.get("/")
        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("""id="theme-toggle""""), "home page header should contain theme toggle button")
        assertTrue(html.contains("sun-icon"), "theme toggle should include sun icon")
        assertTrue(html.contains("moon-icon"), "theme toggle should include moon icon")
        assertTrue(html.contains("autocent-theme"), "commonHead should include theme persistence script")
        assertTrue(html.contains("""src="/static/js/an.js""""), "should load analytics helper")
        assertTrue(html.contains("""src="/m.js""""), "should load proxied Umami tracker")
        assertTrue(html.contains("""src="/r.js""""), "should load proxied Umami recorder on non-parser pages")
        assertTrue(html.contains("""data-before-send="umamiBeforeSend""""), "should register beforeSend scrubber")
        assertTrue(html.contains("""data-performance="true""""), "should enable Web Vitals performance tracking")
        assertTrue(html.contains("""data-errors="true""""), "should enable error tracking")
        assertTrue(!html.contains("https://umami.paresh.is-cool.dev/metrics.js"), "should not expose direct Umami host in HTML")
    }

    @Test
    fun testParserPageExcludesRecorder() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        val response = client.get("/tools/parse")
        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("""src="/m.js""""), "parser page should still load Umami tracker")
        assertTrue(!html.contains("""src="/r.js""""), "parser page MUST exclude session recorder")
        assertTrue(html.contains("parser_tab_switch"), "parser page should track tab switches")
        assertTrue(html.contains("parser_eml_upload"), "parser page should track .eml uploads without content")
    }

    @Test
    fun testHtml404PageIsTracked() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        val response = client.get("/guide/does-not-exist-xyz")
        assertEquals(HttpStatusCode.NotFound, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("""data-page-type="not-found""""), "404 page should mark not-found for analytics")
        assertTrue(html.contains("""src="/m.js""""), "404 page should load Umami tracker")
    }

    @Test
    fun testProxyRejectsUnknownEndpoint() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        // When disabled, /m/api/* returns 204 before allowlist; ensure route resolves cleanly.
        val response = client.post("/m/api/not-allowed")
        assertTrue(response.status == HttpStatusCode.NotFound || response.status == HttpStatusCode.NoContent)
    }

    @Test
    fun testProxyHandlesRecorderEndpoint() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        // recorder.js fetches its configuration with GET, not POST.
        val response = client.get("/m/api/websites/c3542d12-71d0-47a0-a9a4-7dbe1428f318/recorder")
        assertEquals(HttpStatusCode.NoContent, response.status)
        val postResponse = client.post("/m/api/websites/c3542d12-71d0-47a0-a9a4-7dbe1428f318/recorder")
        assertEquals(HttpStatusCode.NotFound, postResponse.status)
    }

    @Test
    fun testProxyRejectsArbitraryWebsitesEndpoint() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        // Umami v3.5 posts events to /api/event, never /api/websites/{id}/send.
        val blocked = client.post("/m/api/websites/c3542d12-71d0-47a0-a9a4-7dbe1428f318/send")
        assertEquals(HttpStatusCode.NotFound, blocked.status)
        val allowed = client.post("/m/api/event")
        assertEquals(HttpStatusCode.NoContent, allowed.status)
    }

    @Test
    fun testPrivacyPolicyExplicitlyScopedToAndroidApp() = testApplication {
        environment {
            config = config.mergeWith(testConfig())
        }
        application {
            module()
        }
        val response = client.get("/privacy")
        assertEquals(HttpStatusCode.OK, response.status)
        val html = response.bodyAsText()
        assertTrue(html.contains("strictly to the Autocent Android app"), "privacy policy should state Android app scope")
    }

}
