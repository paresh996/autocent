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
import org.commonmark.node.BlockQuote
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.Text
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
            summary = "How to generate an App Password and connect Gmail or any supported IMAP host without touching Google Cloud.",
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
                                        attributes["data-umami-event"] = "doc_nav_click"
                                        attributes["data-umami-event-source"] = "index"
                                        attributes["data-umami-event-slug"] = doc.slug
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
                script(type = "module") {
                    unsafe {
                        +"""
                        document.addEventListener("DOMContentLoaded", async function() {
                            const blocks = document.querySelectorAll("pre code.language-mermaid");
                            if (blocks.length === 0) return;
                            try {
                                const rawSources = [];
                                blocks.forEach((codeBlock, idx) => {
                                    const pre = codeBlock.closest('pre');
                                    const container = document.createElement('div');
                                    container.className = 'mermaid-container';
                                    pre.replaceWith(container);
                                    rawSources.push({ container: container, code: codeBlock.textContent });
                                });

                                const { default: mermaid } = await import("https://cdn.jsdelivr.net/npm/mermaid@10/dist/mermaid.esm.min.mjs");

                                async function renderAll(isLight) {
                                    const themeVars = isLight ? {
                                        darkMode: false,
                                        background: '#F0FBF7',
                                        primaryColor: '#E8F5EF',
                                        primaryTextColor: '#062C1E',
                                        primaryBorderColor: '#059669',
                                        lineColor: '#059669',
                                        secondaryColor: '#FFFFFF',
                                        tertiaryColor: '#E8F5EF',
                                        noteBkgColor: '#E8F5EF',
                                        noteTextColor: '#062C1E',
                                        noteBorderColor: '#059669',
                                        actorBkg: '#FFFFFF',
                                        actorBorder: '#059669',
                                        actorTextColor: '#062C1E',
                                        actorLineColor: '#059669',
                                        signalColor: '#062C1E',
                                        signalTextColor: '#062C1E',
                                        labelBoxBkgColor: '#FFFFFF',
                                        labelBoxBorderColor: '#059669',
                                        labelTextColor: '#062C1E',
                                        loopTextColor: '#062C1E'
                                    } : {
                                        darkMode: true,
                                        background: '#06100D',
                                        primaryColor: '#14221F',
                                        primaryTextColor: '#ECFDF5',
                                        primaryBorderColor: '#34D399',
                                        lineColor: '#6EE7B7',
                                        secondaryColor: '#070D0B',
                                        tertiaryColor: '#14221F',
                                        noteBkgColor: '#14221F',
                                        noteTextColor: '#ECFDF5',
                                        noteBorderColor: '#34D399',
                                        actorBkg: '#14221F',
                                        actorBorder: '#34D399',
                                        actorTextColor: '#ECFDF5',
                                        actorLineColor: '#34D399',
                                        signalColor: '#ECFDF5',
                                        signalTextColor: '#ECFDF5',
                                        labelBoxBkgColor: '#14221F',
                                        labelBoxBorderColor: '#34D399',
                                        labelTextColor: '#ECFDF5',
                                        loopTextColor: '#ECFDF5'
                                    };

                                    mermaid.initialize({
                                        startOnLoad: false,
                                        theme: isLight ? 'neutral' : 'dark',
                                        themeVariables: themeVars
                                    });

                                    for (let i = 0; i < rawSources.length; i++) {
                                        const item = rawSources[i];
                                        item.container.innerHTML = '';
                                        const id = 'mermaid-render-' + i + '-' + (isLight ? 'light' : 'dark') + '-' + Date.now();
                                        try {
                                            const { svg } = await mermaid.render(id, item.code);
                                            item.container.innerHTML = svg;
                                        } catch (e) {
                                            console.error("Mermaid render error:", e);
                                            if (window.autocentError) window.autocentError(e, { source: "mermaid_render" });
                                        }
                                    }
                                }

                                const initialLight = document.documentElement.getAttribute("data-theme") === "light";
                                await renderAll(initialLight);

                                const observer = new MutationObserver((mutations) => {
                                    mutations.forEach(async (mutation) => {
                                        if (mutation.type === "attributes" && mutation.attributeName === "data-theme") {
                                            const isLight = document.documentElement.getAttribute("data-theme") === "light";
                                            await renderAll(isLight);
                                        }
                                    });
                                });
                                observer.observe(document.documentElement, { attributes: true, attributeFilter: ["data-theme"] });
                            } catch (e) {
                                console.error("Failed to initialize Mermaid:", e);
                                if (window.autocentError) window.autocentError(e, { source: "mermaid_init" });
                            }
                        });
                        """.trimIndent()
                    }
                }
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
                                                attributes["data-umami-event"] = "doc_nav_click"
                                                attributes["data-umami-event-source"] = "sidebar"
                                                attributes["data-umami-event-slug"] = item.slug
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
                                            attributes["data-umami-event"] = "doc_nav_click"
                                            attributes["data-umami-event-source"] = "pager_prev"
                                            attributes["data-umami-event-slug"] = prev.slug
                                            span { +"Previous" }
                                            b { +prev.title }
                                        }
                                    }
                                    if (next != null) {
                                        a(href = "/docs/${next.slug}", classes = "docs-pg next") {
                                            attributes["data-umami-event"] = "doc_nav_click"
                                            attributes["data-umami-event-source"] = "pager_next"
                                            attributes["data-umami-event-slug"] = next.slug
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

    private val alertRegex = Regex("""^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)\](?:\s*|\n|$)""", RegexOption.IGNORE_CASE)

    private fun alertDisplayTitle(type: String): String = when (type.uppercase()) {
        "NOTE" -> "Note"
        "TIP" -> "Tip"
        "IMPORTANT" -> "Important"
        "WARNING" -> "Warning"
        "CAUTION" -> "Caution"
        else -> type.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }

    internal fun renderMarkdown(markdown: String): String {
        val document = parser.parse(markdown)
        val alertTypes = mutableMapOf<Node, String>()
        val alertTitleParagraphs = mutableSetOf<Node>()

        document.accept(object : AbstractVisitor() {
            override fun visit(blockQuote: BlockQuote) {
                val firstPara = blockQuote.firstChild as? Paragraph
                val firstChild = firstPara?.firstChild
                if (firstChild is Text) {
                    val match = alertRegex.find(firstChild.literal)
                    if (match != null) {
                        val type = match.groupValues[1].uppercase()
                        alertTypes[blockQuote] = type

                        val remaining = firstChild.literal.substring(match.value.length)
                        if (remaining.isNotEmpty()) {
                            firstChild.literal = remaining
                        } else {
                            val next = firstChild.next
                            firstChild.unlink()
                            if (next is SoftLineBreak) {
                                next.unlink()
                            }
                            (firstPara.firstChild as? Text)?.let { newFirst ->
                                newFirst.literal = newFirst.literal.trimStart()
                            }
                            if (firstPara.firstChild == null) {
                                firstPara.unlink()
                            }
                        }

                        val titlePara = Paragraph()
                        val titleText = Text(alertDisplayTitle(type))
                        titlePara.appendChild(titleText)
                        alertTitleParagraphs.add(titlePara)

                        val insertBeforeTarget = blockQuote.firstChild
                        if (insertBeforeTarget != null) {
                            insertBeforeTarget.insertBefore(titlePara)
                        } else {
                            blockQuote.appendChild(titlePara)
                        }
                    }
                }
                super.visit(blockQuote)
            }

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
                        if (parent is Paragraph && parent.firstChild == null) {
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
                    if (node is Link && tagName == "a") {
                        val href = attributes["href"].orEmpty()
                        if (href.startsWith("http://") || href.startsWith("https://")) {
                            attributes["target"] = "_blank"
                            attributes["rel"] = "noopener noreferrer"
                        }
                    }
                    if (tagName == "table") {
                        attributes["class"] = "docs-table"
                    }
                    if (node is Image && tagName == "img") {
                        attributes["loading"] = "lazy"
                        attributes["class"] = "docs-img"
                    }
                    if (node is BlockQuote && tagName == "blockquote") {
                        val alertType = alertTypes[node]
                        if (alertType != null) {
                            attributes["class"] = "docs-alert docs-alert-${alertType.lowercase()}"
                        } else {
                            attributes["class"] = "docs-quote"
                        }
                    }
                    if (node is Paragraph && tagName == "p" && alertTitleParagraphs.contains(node)) {
                        attributes["class"] = "docs-alert-title"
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

        .docs-alert { margin: 20px 0; padding: 16px 20px; border-left: 4px solid var(--alert-color); background: var(--alert-bg); border-radius: 0 14px 14px 0; color: #D1E3DD; }
        .docs-alert p { margin: 6px 0; }
        .docs-alert-title { display: flex; align-items: center; gap: 8px; font-weight: 700; font-size: 13.5px; letter-spacing: .03em; margin: 0 0 4px !important; color: var(--alert-color); text-transform: uppercase; }
        .docs-alert-title::before { content: ""; display: inline-block; width: 16px; height: 16px; flex-shrink: 0; background-color: currentColor; mask: var(--alert-icon) no-repeat center / contain; -webkit-mask: var(--alert-icon) no-repeat center / contain; }

        .docs-alert-note { --alert-color: #60A5FA; --alert-bg: rgba(96,165,250,.08); --alert-icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='black' d='M0 8a8 8 0 1 1 16 0A8 8 0 0 1 0 8Zm8-6.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13ZM6.5 7.75A.75.75 0 0 1 7.25 7h1a.75.75 0 0 1 .75.75v2.75h.25a.75.75 0 0 1 0 1.5h-2a.75.75 0 0 1 0-1.5h.25v-2h-.25a.75.75 0 0 1-.75-.75ZM8 6a1 1 0 1 1 0-2 1 1 0 0 1 0 2Z'/%3E%3C/svg%3E"); }
        .docs-alert-tip { --alert-color: #34D399; --alert-bg: rgba(52,211,153,.08); --alert-icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='black' d='M8 1.5c-2.363 0-4 1.69-4 3.75 0 1.256.545 2.296 1.29 3.056.402.41.71.93.85 1.514h3.72c.14-.583.448-1.104.85-1.514C11.455 7.546 12 6.506 12 5.25 12 3.19 10.363 1.5 8 1.5ZM6 11.5a.5.5 0 0 1 .5-.5h3a.5.5 0 0 1 .5.5v.5H6v-.5Zm1 2a.5.5 0 0 1 .5-.5h1a.5.5 0 0 1 .5.5v.25a.75.75 0 0 1-.75.75h-.5a.75.75 0 0 1-.75-.75V13.5Z'/%3E%3C/svg%3E"); }
        .docs-alert-important { --alert-color: #A78BFA; --alert-bg: rgba(167,139,250,.08); --alert-icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='black' d='M0 8a8 8 0 1 1 16 0A8 8 0 0 1 0 8Zm8-6.5a6.5 6.5 0 1 0 0 13 6.5 6.5 0 0 0 0-13ZM7.25 4.75a.75.75 0 0 1 1.5 0v3.5a.75.75 0 0 1-1.5 0v-3.5ZM8 11a1 1 0 1 1 0-2 1 1 0 0 1 0 2Z'/%3E%3C/svg%3E"); }
        .docs-alert-warning { --alert-color: #FBBF24; --alert-bg: rgba(251,191,36,.08); --alert-icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='black' d='M6.457 1.047c.659-1.234 2.427-1.234 3.086 0l6.082 11.378A1.75 1.75 0 0 1 14.082 15H1.918a1.75 1.75 0 0 1-1.543-2.575L6.457 1.047ZM8 5a.75.75 0 0 0-.75.75v3.5a.75.75 0 0 0 1.5 0v-3.5A.75.75 0 0 0 8 5Zm0 7a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z'/%3E%3C/svg%3E"); }
        .docs-alert-caution { --alert-color: #F87171; --alert-bg: rgba(248,113,113,.08); --alert-icon: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath fill='black' d='M4.47.22A.75.75 0 0 1 5 0h6a.75.75 0 0 1 .53.22l4.25 4.25c.141.14.22.331.22.53v6a.75.75 0 0 1-.22.53l-4.25 4.25A.75.75 0 0 1 11 16H5a.75.75 0 0 1-.53-.22L.22 11.53A.75.75 0 0 1 0 11V5a.75.75 0 0 1 .22-.53L4.47.22Zm.84 1.28L1.5 5.25v5.5l3.81 3.81h5.38l3.81-3.81v-5.5L10.69 1.5H5.31ZM8 4a.75.75 0 0 1 .75.75v3.5a.75.75 0 0 1-1.5 0v-3.5A.75.75 0 0 1 8 4Zm0 7a1 1 0 1 1 0-2 1 1 0 0 1 0 2Z'/%3E%3C/svg%3E"); }

        .mermaid-container { margin: 28px 0; padding: 22px; background: #06100D; border: 1px solid var(--line); border-radius: 20px; overflow-x: auto; display: flex; justify-content: center; align-items: center; }
        [data-theme="light"] .mermaid-container { background: #F0FBF7; border-color: rgba(5,150,105,.25); box-shadow: 0 4px 16px -4px rgba(0,0,0,.04); }
        .mermaid-container svg { min-width: 680px; max-width: 100%; height: auto !important; display: block; margin: 0 auto; }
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
