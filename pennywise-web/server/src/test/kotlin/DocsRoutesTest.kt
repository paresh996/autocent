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

    @Test
    fun `github alert callouts render as styled alerts and strip raw brackets`() = routingOnly {
        val emailBridgeHtml = client.get("/docs/email-bridge-setup").bodyAsText()
        assertTrue(emailBridgeHtml.contains("""class="docs-alert docs-alert-note""""), "email-bridge-setup should contain note alert blockquote")
        assertTrue(emailBridgeHtml.contains("""class="docs-alert docs-alert-tip""""), "email-bridge-setup should contain tip alert blockquote")
        assertTrue(emailBridgeHtml.contains("""<p class="docs-alert-title">Note</p>"""), "note alert should render Note title paragraph")
        assertTrue(emailBridgeHtml.contains("""<p class="docs-alert-title">Tip</p>"""), "tip alert should render Tip title paragraph")
        assertFalse(emailBridgeHtml.contains("[!NOTE]"), "raw [!NOTE] should be stripped")
        assertFalse(emailBridgeHtml.contains("[!TIP]"), "raw [!TIP] should be stripped")
    }

    @Test
    fun `renderMarkdown handles all github alert types cleanly`() {
        val sample = """
            > [!NOTE]
            > This is a note.

            > [!TIP]
            > This is a tip.

            > [!IMPORTANT]
            > This is important.

            > [!WARNING]
            > This is a warning.

            > [!CAUTION]
            > This is a caution.
        """.trimIndent()

        val html = DocsViews.renderMarkdown(sample)
        assertTrue(html.contains("""class="docs-alert docs-alert-note""""))
        assertTrue(html.contains("""class="docs-alert docs-alert-tip""""))
        assertTrue(html.contains("""class="docs-alert docs-alert-important""""))
        assertTrue(html.contains("""class="docs-alert docs-alert-warning""""))
        assertTrue(html.contains("""class="docs-alert docs-alert-caution""""))
        assertTrue(html.contains("""<p class="docs-alert-title">Note</p>"""))
        assertTrue(html.contains("""<p class="docs-alert-title">Tip</p>"""))
        assertTrue(html.contains("""<p class="docs-alert-title">Important</p>"""))
        assertTrue(html.contains("""<p class="docs-alert-title">Warning</p>"""))
        assertTrue(html.contains("""<p class="docs-alert-title">Caution</p>"""))
        assertFalse(html.contains("[!NOTE]"))
        assertFalse(html.contains("[!TIP]"))
        assertFalse(html.contains("[!IMPORTANT]"))
        assertFalse(html.contains("[!WARNING]"))
        assertFalse(html.contains("[!CAUTION]"))
    }

    @Test
    fun `doc pages with mermaid diagrams include client side mermaid script and styling`() = routingOnly {
        val html = client.get("/docs/email-bridge-setup").bodyAsText()
        assertTrue(html.contains("cdn.jsdelivr.net/npm/mermaid"), "email-bridge-setup should load client-side mermaid script")
        assertTrue(html.contains("language-mermaid"), "email-bridge-setup should contain language-mermaid code block")
        assertTrue(html.contains("mermaid-container"), "docs page styles should include mermaid-container styling")
    }
}
