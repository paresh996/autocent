package com.example

import com.example.ui.DocsViews
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DocsRoutesTest {

    private fun routingOnly(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        application { configureRouting() }
        block()
    }

    @Test
    fun `docs index and every doc page return 200 and unknown slug returns 404`() = routingOnly {
        DocsViews.paths.forEach { path ->
            val response = client.get(path)
            assertEquals(HttpStatusCode.OK, response.status, "no page at $path")
        }
        assertEquals(HttpStatusCode.NotFound, client.get("/docs/not-a-doc").status)
    }

    @Test
    fun `header includes Docs nav link and markdown tables and links render cleanly`() = routingOnly {
        val compareHtml = client.get("/docs/email-sync-oauth-vs-imap").bodyAsText()
        assertTrue(compareHtml.contains("""href="/docs""""), "header should link to /docs")
        assertTrue(compareHtml.contains("<table"), "GFM comparison table should render as HTML table")
        assertTrue(compareHtml.contains("""href="/docs/imap-app-password-setup""""), "relative .md link should rewrite to /docs/{slug}")
        assertTrue(compareHtml.contains("""href="/docs/google-oauth-setup""""), "relative .md link should rewrite to /docs/{slug}")
        assertFalse(compareHtml.contains("""class="docs-img""""), "missing screenshot files should not render broken doc images")
        assertFalse(compareHtml.contains("email-guides/compare-01"), "missing screenshot paths should be stripped")
    }

    @Test
    fun `guide email sync links to docs pages in web mode`() = routingOnly {
        val guideHtml = client.get("/guide/email-sync").bodyAsText()
        assertTrue(guideHtml.contains("""href="/docs/imap-app-password-setup""""), "email-sync guide should link to IMAP doc")
        assertTrue(guideHtml.contains("""href="/docs/google-oauth-setup""""), "email-sync guide should link to OAuth doc")
        assertTrue(guideHtml.contains("""href="/docs/email-sync-oauth-vs-imap""""), "email-sync guide should link to comparison doc")
    }
}
