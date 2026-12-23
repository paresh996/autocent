package com.example.ui

import com.example.ui.SharedComponents.commonHead
import com.example.ui.SharedComponents.commonStyles
import com.example.ui.SharedComponents.siteFooter
import com.example.ui.SharedComponents.siteHeader
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import io.ktor.server.response.*
import kotlinx.html.*
import org.commonmark.Extension
import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.heading.anchor.HeadingAnchorExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.parser.Parser
import org.commonmark.renderer.html.AttributeProvider
import org.commonmark.renderer.html.HtmlRenderer
import java.io.File

/**
 * Serves technical Markdown documentation from `/docs/{slug}`, rendered with CommonMark.
 *
 * At Docker runtime, the Markdown files and optional screenshot folder are copied into
 * `server/src/main/resources/docs/` and `static/docs-images/email-guides/` by the Dockerfile.
 * During local development and tests, falls back to reading `../docs/` or `../../docs/`
 * directly from the repository so edits appear immediately.
 */
object DocsViews {

    data class DocEntry(
        val slug: String,
        val fileName: String,
        val group: String,
        val title: String,
        val summary: String,
    )

    val entries: List<DocEntry> = listOf(
        DocEntry(
            slug = "email-sync-oauth-vs-imap",
            fileName = "email-sync-oauth-vs-imap.md",
            group = "Email authentication",
            title = "IMAP + App Password vs Google OAuth 2.0",
            summary = "Side-by-side comparison of setup effort, token lifetime, red banner warning, providers, and Google Drive backups.",
        ),
        DocEntry(
            slug = "imap-app-password-setup",
            fileName = "imap-app-password-setup.md",
            group = "Email authentication",
            title = "IMAP + App Password setup",
            summary = "How to generate a 16-character App Password, enable IMAP, and connect Gmail or any IMAP host without Google Cloud.",
        ),
        DocEntry(
            slug = "google-oauth-setup",
            fileName = "google-oauth-setup.md",
            group = "Email authentication",
            title = "Google OAuth 2.0 setup (your own Client ID)",
            summary = "Create a free Google Cloud Client ID, publish it to In production, understand the unverified banner, and enable Drive + Gmail.",
        ),
        DocEntry(
            slug = "email-bridge-setup",
            fileName = "email-bridge-setup.md",
            group = "Real-time delivery",
            title = "Self-hosted Email Bridge setup",
            summary = "Watch your inbox 24/7 on a lightweight Docker server with read-only IMAPS IDLE and HTTPS.",
        ),
        DocEntry(
            slug = "email-ntfy-setup",
            fileName = "email-ntfy-setup.md",
            group = "Real-time delivery",
            title = "Real-time wake-up via ntfy",
            summary = "Get 1 to 5 second email sync pings through ntfy with minimal phone battery drain and no foreground service.",
        ),
    )

    private val entriesBySlug = entries.associateBy { it.slug }
    private val entriesByFile = entries.associateBy { it.fileName }
    private val groups = entries.map { it.group }.distinct()

    val paths: List<String> = listOf("/docs") + entries.map { "/docs/${it.slug}" }

    private val extensions: List<Extension> = listOf(
        TablesExtension.create(),
        AutolinkExtension.create(),
        HeadingAnchorExtension.create(),
    )

    private val parser: Parser = Parser.builder()
        .extensions(extensions)
        .build()

    suspend fun ApplicationCall.respondDocsIndex() {
        respondHtml(HttpStatusCode.OK) {
            lang = "en"
            head {
                commonHead(
                    pageTitle = "Docs - ${BrandConfig.APP_NAME}",
                    description = "Technical setup guides for ${BrandConfig.APP_NAME}: IMAP App Passwords, self-created Google OAuth 2.0 Client IDs, Email Bridge, and ntfy.",
                    canonicalPath = "/docs",
                )
                style { unsafe { +(commonStyles + docsStyles) } }
            }
            body {
                siteHeader(currentPage = "docs")
                main(classes = "docs-wrap") {
                    header(classes = "docs-hero") {
                        span(classes = "eyebrow") { +"Technical Documentation" }
                        h1 { +"${BrandConfig.APP_NAME} Docs" }
                        p(classes = "lede") {
                            +"Step-by-step setup guides synced directly from the repository Markdown files. Pick a topic below or browse the "
                            a(href = "/guide") { +"visual app guide" }
                            +"."
                        }
                    }

                    groups.forEach { groupName ->
                        val groupDocs = entries.filter { it.group == groupName }
                        section(classes = "docs-group") {
                            h2(classes = "docs-group-title") { +groupName }
                            div(classes = "docs-grid") {
                                groupDocs.forEach { doc ->
                                    a(href = "/docs/${doc.slug}", classes = "docs-card") {
                                        div(classes = "docs-card-top") {
                                            span(classes = "docs-card-file") { +doc.fileName }
                                        }
                                        h3 { +doc.title }
                                        p { +doc.summary }
                                        span(classes = "docs-card-cta") { +"Read guide ->" }
                                    }
                                }
                            }
                        }
                    }
                }
                siteFooter()
            }
        }
    }

    suspend fun ApplicationCall.respondDocPage(slug: String): Boolean {
        val entry = entriesBySlug[slug] ?: return false
        val markdown = loadDocMarkdown(entry.fileName) ?: return false
        val renderedHtml = renderMarkdown(markdown)
        val idx = entries.indexOf(entry)
        val prev = entries.getOrNull(idx - 1)
        val next = entries.getOrNull(idx + 1)

        respondHtml(HttpStatusCode.OK) {
            lang = "en"
            head {
                commonHead(
                    pageTitle = "${entry.title} - ${BrandConfig.APP_NAME} Docs",
                    description = entry.summary,
                    canonicalPath = "/docs/${entry.slug}",
                )
                style { unsafe { +(commonStyles + docsStyles) } }
            }
            body {
                siteHeader(currentPage = "docs")
                main(classes = "docs-wrap") {
                    div(classes = "docs-topbar") {
                        nav(classes = "docs-crumbs") {
                            attributes["aria-label"] = "Breadcrumb"
                            a(href = "/docs") { +"Docs" }
                            span { +"/" }
                            span { +entry.group }
                        }
                        a(
                            href = "${BrandConfig.REPO_URL}/blob/main/docs/${entry.fileName}",
                            target = "_blank",
                            classes = "docs-source-link",
                        ) {
                            attributes["rel"] = "noopener noreferrer"
                            +"View Markdown on GitHub"
                        }
                    }

                    div(classes = "docs-shell") {
                        aside(classes = "docs-sidebar") {
                            div(classes = "docs-sidebar-inner") {
                                p(classes = "docs-sidebar-title") { +"All Docs" }
                                groups.forEach { groupName ->
                                    p(classes = "docs-sidebar-group") { +groupName }
                                    nav {
                                        entries.filter { it.group == groupName }.forEach { item ->
                                            a(
                                                href = "/docs/${item.slug}",
                                                classes = if (item.slug == entry.slug) "active" else "",
                                            ) {
                                                +item.title
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        article(classes = "docs-article") {
                            unsafe { +renderedHtml }

                            if (prev != null || next != null) {
                                nav(classes = "docs-pager") {
                                    if (prev != null) {
                                        a(href = "/docs/${prev.slug}", classes = "docs-pg") {
                                            span { +"Previous" }
                                            b { +prev.title }
                                        }
                                    }
                                    if (next != null) {
                                        a(href = "/docs/${next.slug}", classes = "docs-pg next") {
                                            span { +"Next" }
                                            b { +next.title }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                siteFooter()
            }
        }
        return true
    }

    internal fun renderMarkdown(markdown: String): String {
        val document = parser.parse(markdown)
        document.accept(object : AbstractVisitor() {
            override fun visit(link: Link) {
                link.destination = rewriteDocLink(link.destination)
                super.visit(link)
            }

            override fun visit(image: Image) {
                val dest = image.destination.orEmpty()
                if (isRelativeDocImage(dest)) {
                    val normalized = dest.removePrefix("./").removePrefix("docs/")
                    if (docImageExists(normalized)) {
                        image.destination = "/static/docs-images/${normalized.removePrefix("images/")}"
                        super.visit(image)
                    } else {
                        // Drop missing screenshot placeholders cleanly so no broken image icon renders.
                        val parent = image.parent
                        image.unlink()
                        if (parent is org.commonmark.node.Paragraph && parent.firstChild == null) {
                            parent.unlink()
                        }
                    }
                } else {
                    super.visit(image)
                }
            }
        })

        val renderer = HtmlRenderer.builder()
            .extensions(extensions)
            .escapeHtml(true)
            .attributeProviderFactory {
                AttributeProvider { node, tagName, attributes ->
                    if (tagName == "a") {
                        val href = attributes["href"].orEmpty()
                        if (href.startsWith("http://") || href.startsWith("https://")) {
                            attributes["target"] = "_blank"
                            attributes["rel"] = "noopener noreferrer"
                        }
                    }
                    if (tagName == "table") {
                        attributes["class"] = "docs-table"
                    }
                    if (tagName == "img") {
                        attributes["loading"] = "lazy"
                        attributes["class"] = "docs-img"
                    }
                    if (node is org.commonmark.node.BlockQuote && tagName == "blockquote") {
                        attributes["class"] = "docs-quote"
                    }
                }
            }
            .build()

        return renderer.render(document)
    }

    internal fun rewriteDocLink(destination: String?): String {
        if (destination.isNullOrBlank()) return ""
        if (destination.startsWith("http://") ||
            destination.startsWith("https://") ||
            destination.startsWith("mailto:") ||
            destination.startsWith("#") ||
            destination.startsWith("/")
        ) {
            return destination
        }

        val (pathPart, fragment) = destination.split("#", limit = 2).let { parts ->
            parts[0] to parts.getOrNull(1)
        }
        val cleanFile = pathPart.removePrefix("./").removePrefix("docs/")
        val targetEntry = entriesByFile[cleanFile]
        val suffix = if (!fragment.isNullOrBlank()) "#$fragment" else ""
        return if (targetEntry != null) {
            "/docs/${targetEntry.slug}$suffix"
        } else if (cleanFile.endsWith(".md")) {
            "${BrandConfig.REPO_URL}/blob/main/docs/$cleanFile$suffix"
        } else {
            destination
        }
    }

    private fun isRelativeDocImage(destination: String): Boolean {
        return destination.isNotBlank() &&
            !destination.startsWith("http://") &&
            !destination.startsWith("https://") &&
            !destination.startsWith("/") &&
            (destination.startsWith("images/") ||
                destination.startsWith("./images/") ||
                destination.startsWith("docs/images/"))
    }

    private fun docImageExists(relativeUnderDocs: String): Boolean {
        val normalized = relativeUnderDocs.removePrefix("images/")
        val resourcePath = "/static/docs-images/$normalized"
        if (DocsViews::class.java.getResource(resourcePath) != null) return true
        val devCandidates = listOf(
            File("../docs/images/$normalized"),
            File("../../docs/images/$normalized"),
            File("docs/images/$normalized"),
        )
        return devCandidates.any { it.isFile }
    }

    private fun loadDocMarkdown(fileName: String): String? {
        DocsViews::class.java.getResourceAsStream("/docs/$fileName")?.use { stream ->
            return stream.bufferedReader(Charsets.UTF_8).readText()
        }
        val devCandidates = listOf(
            File("../docs/$fileName"),
            File("../../docs/$fileName"),
            File("docs/$fileName"),
        )
        return devCandidates.firstOrNull { it.isFile }?.readText(Charsets.UTF_8)
    }

    private val docsStyles = """
        .docs-wrap { max-width: 1240px; margin: 0 auto; padding: 14px 28px 64px; }
        .docs-hero { max-width: 780px; padding: 26px 0 34px; }
        .docs-hero h1 { font-size: clamp(34px, 5vw, 50px); line-height: 1.06; margin: 10px 0 14px; font-weight: 800; background: linear-gradient(135deg, #ECFDF5 30%, #6EE7B7 100%); -webkit-background-clip: text; -webkit-text-fill-color: transparent; background-clip: text; }
        .docs-group { margin: 30px 0 46px; }
        .docs-group-title { font-size: 22px; margin: 0 0 16px; color: var(--text); }
        .docs-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 16px; }
        .docs-card { display: flex; flex-direction: column; gap: 10px; padding: 22px; background: var(--surface); border: 1px solid var(--line-soft); border-radius: 18px; text-decoration: none; color: inherit; transition: border-color .18s, transform .18s, background .18s; }
        .docs-card:hover { border-color: var(--blue); background: var(--surface-2); transform: translateY(-2px); }
        .docs-card-file { font-family: var(--mono); font-size: 11.5px; color: var(--blue); background: rgba(52,211,153,.08); border: 1px solid var(--line); border-radius: 7px; padding: 3px 8px; }
        .docs-card h3 { margin: 4px 0 0; font-size: 19px; color: var(--text); }
        .docs-card p { margin: 0; font-size: 15px; color: #C2D4CE; line-height: 1.55; flex: 1; }
        .docs-card-cta { font-size: 14px; font-weight: 700; color: var(--blue); margin-top: 6px; }

        .docs-topbar { display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; padding: 12px 0 24px; }
        .docs-crumbs { display: flex; align-items: center; gap: 10px; font-size: 14.5px; color: var(--muted); }
        .docs-crumbs a { color: var(--muted); text-decoration: none; }
        .docs-crumbs a:hover { color: var(--blue); }
        .docs-source-link { font-family: var(--mono); font-size: 12.5px; color: var(--blue); text-decoration: none; border: 1px solid var(--line); border-radius: 999px; padding: 6px 14px; background: rgba(52,211,153,.06); }
        .docs-source-link:hover { background: rgba(52,211,153,.14); }

        .docs-shell { display: grid; grid-template-columns: 260px minmax(0, 1fr); gap: 40px; align-items: start; }
        .docs-sidebar-inner { position: sticky; top: 96px; background: var(--surface); border: 1px solid var(--line-soft); border-radius: 18px; padding: 18px; }
        .docs-sidebar-title { font-family: var(--mono); font-size: 11px; letter-spacing: .12em; text-transform: uppercase; color: var(--blue); margin: 0 0 12px; }
        .docs-sidebar-group { font-size: 12.5px; font-weight: 700; color: var(--muted); margin: 14px 0 6px; }
        .docs-sidebar nav { display: flex; flex-direction: column; gap: 4px; }
        .docs-sidebar nav a { font-size: 14px; line-height: 1.4; color: #C2D4CE; text-decoration: none; padding: 6px 10px; border-radius: 10px; transition: background .15s, color .15s; }
        .docs-sidebar nav a:hover { background: rgba(255,255,255,.05); color: var(--text); }
        .docs-sidebar nav a.active { background: rgba(52,211,153,.14); color: var(--blue); font-weight: 700; }

        .docs-article { min-width: 0; max-width: 820px; background: var(--surface); border: 1px solid var(--line-soft); border-radius: 24px; padding: 34px 40px; }
        .docs-article h1 { font-size: clamp(28px, 4vw, 40px); line-height: 1.12; margin: 0 0 18px; color: var(--text); }
        .docs-article h2 { font-size: 23px; margin: 38px 0 12px; padding-top: 18px; border-top: 1px solid var(--line-soft); color: var(--text); }
        .docs-article h3 { font-size: 18px; margin: 24px 0 8px; color: var(--text); }
        .docs-article p { color: #C2D4CE; margin: 12px 0; line-height: 1.68; }
        .docs-article ul, .docs-article ol { color: #C2D4CE; padding-left: 22px; margin: 12px 0; }
        .docs-article li { margin: 8px 0; line-height: 1.62; }
        .docs-article a { color: var(--blue); text-underline-offset: 3px; }
        .docs-article code { font-family: var(--mono); font-size: .88em; color: #A7F3D0; background: rgba(52,211,153,.09); border: 1px solid var(--line); border-radius: 6px; padding: 1px 6px; }
        .docs-article pre { background: #06100D; border: 1px solid var(--line); border-radius: 14px; padding: 16px 18px; overflow-x: auto; margin: 16px 0; }
        .docs-article pre code { background: none; border: 0; padding: 0; color: #D1FAE5; font-size: 13.5px; line-height: 1.55; }
        .docs-article blockquote, .docs-quote { margin: 18px 0; padding: 12px 18px; border-left: 3px solid var(--blue); background: rgba(52,211,153,.06); border-radius: 0 12px 12px 0; color: #D1E3DD; }
        .docs-article blockquote p { margin: 6px 0; }
        .docs-article hr { border: 0; border-top: 1px solid var(--line-soft); margin: 28px 0; }
        .docs-table { width: 100%; border-collapse: collapse; margin: 18px 0; font-size: 14.5px; display: block; overflow-x: auto; }
        .docs-table th, .docs-table td { border: 1px solid var(--line-soft); padding: 10px 14px; text-align: left; vertical-align: top; }
        .docs-table th { background: var(--surface-2); color: var(--text); font-weight: 700; }
        .docs-table td { color: #C2D4CE; }
        .docs-img { max-width: 100%; height: auto; border-radius: 14px; border: 1px solid var(--line); margin: 16px 0; display: block; }

        .docs-pager { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 44px; padding-top: 26px; border-top: 1px solid var(--line-soft); }
        .docs-pg { display: flex; flex-direction: column; gap: 4px; padding: 16px 18px; border: 1px solid var(--line-soft); border-radius: 14px; text-decoration: none; color: inherit; background: var(--surface-2); transition: border-color .15s, transform .15s; }
        .docs-pg:hover { border-color: var(--blue); transform: translateY(-2px); }
        .docs-pg span { font-size: 12.5px; color: var(--muted); }
        .docs-pg b { font-size: 15.5px; color: var(--text); }
        .docs-pg.next { text-align: right; grid-column: 2; }

        @media (max-width: 960px) {
          .docs-shell { grid-template-columns: 1fr; gap: 20px; }
          .docs-sidebar-inner { position: static; }
        }
        @media (max-width: 640px) {
          .docs-wrap { padding: 10px 16px 40px; }
          .docs-article { padding: 22px 18px; border-radius: 18px; }
          .docs-pager { grid-template-columns: 1fr; }
          .docs-pg.next { grid-column: 1; }
        }
    """
}
