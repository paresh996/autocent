package com.example.ui

import com.example.ui.SharedComponents.commonHead
import com.example.ui.SharedComponents.commonStyles
import com.example.ui.SharedComponents.siteFooter
import com.example.ui.SharedComponents.siteHeader
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.html.*
import kotlinx.html.*

/**
 * /sponsor: Page displaying UPI payment details for sponsoring Autocent development.
 * Supports desktop visitors with a scannable UPI QR code, a copyable UPI ID, and
 * mobile visitors with a direct tap-to-pay button (upi://pay?pa=YOUR_UPI_ID&pn=Paresh%20Kalinani&cu=INR).
 */
object SponsorViews {

    const val UPI_ID = "paresh996@ybl"
    const val PAYEE_NAME = "Paresh Kalinani"
    const val UPI_URI = "upi://pay?pa=$UPI_ID&pn=Paresh%20Kalinani&cu=INR"

    suspend fun ApplicationCall.respondSponsorPage() {
        val appName = BrandConfig.APP_NAME
        respondHtml(HttpStatusCode.OK) {
            lang = "en"
            head {
                commonHead(
                    "Sponsor $appName",
                    "Support development of $appName. Pay via UPI QR code, copyable UPI ID, or mobile tap-to-pay.",
                    "/sponsor",
                )
                style { unsafe { +commonStyles; +sponsorStyles } }
            }
            body {
                siteHeader(currentPage = "sponsor")
                main(classes = "support-wrap") {
                    section(classes = "support-hero") {
                        h1 { +"Support $appName" }
                        p(classes = "support-lede") {
                            +"$appName is completely free and open source with no ads, or Pro subscriptions. "
                            +"Donation is optional, it will help me cover AI tokens and hosting costs."
                        }
                    }

                    div(classes = "support-card") {
                        // Desktop / Tablet Section: QR Code
                        div(classes = "support-section qr-section") {
                            span(classes = "support-badge") { +"Desktop / Tablet" }
                            h2 { +"Scan QR Code" }
                            p { +"Scan with any UPI payment app (Google Pay, PhonePe, Paytm, BHIM, Cred, etc.)" }

                            div(classes = "qr-container") {
                                div(classes = "qr-frame") { id = "qrcode-canvas-wrap" }
                            }
                        }

                        hr(classes = "support-divider")

                        // Copyable UPI ID Section
                        div(classes = "support-section upi-id-section") {
                            span(classes = "support-badge") { +"UPI ID" }
                            h2 { +"Copy UPI ID" }
                            div(classes = "upi-box") {
                                div(classes = "upi-details") {
                                    div(classes = "upi-id-text") { +UPI_ID }
                                }
                                button(classes = "btn btn-secondary copy-btn") {
                                    attributes["type"] = "button"
                                    attributes["onclick"] = "copyUpiId()"
                                    attributes["id"] = "copy-upi-btn"
                                    attributes["data-umami-event"] = "copy_upi_id"
                                    +"Copy UPI ID"
                                }
                            }
                            div(classes = "copy-toast") { id = "copy-toast"; +"UPI ID copied to clipboard!" }
                        }

                        hr(classes = "support-divider")

                        // Mobile Tap-to-Pay Section
                        div(classes = "support-section mobile-pay-section") {
                            span(classes = "support-badge") { +"Mobile Users" }
                            h2 { +"Tap to Pay" }
                            p { +"Tap the button below to open your installed UPI app." }
                            a(href = UPI_URI, classes = "btn btn-primary tap-to-pay-btn") {
                                attributes["data-umami-event"] = "upi_tap_to_pay"
                                attributes["data-umami-event-source"] = "sponsor_page"
                                unsafe {
                                    +"""<svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="2"><path stroke-linecap="round" stroke-linejoin="round" d="M12 18h.01M8 21h8a2 2 0 002-2V5a2 2 0 00-2-2H8a2 2 0 00-2 2v14a2 2 0 002 2z"/></svg>"""
                                }
                                span { +"Pay via UPI App" }
                            }
                        }
                    }
                }

                script {
                    unsafe {
                        +"""
                        function copyUpiId() {
                            var upiId = "$UPI_ID";
                            var btn = document.getElementById("copy-upi-btn");
                            var toast = document.getElementById("copy-toast");

                            if (navigator.clipboard && navigator.clipboard.writeText) {
                                navigator.clipboard.writeText(upiId).then(showCopied).catch(fallbackCopy);
                            } else {
                                fallbackCopy();
                            }

                            function fallbackCopy() {
                                try {
                                    var input = document.createElement("input");
                                    input.value = upiId;
                                    document.body.appendChild(input);
                                    input.select();
                                    document.execCommand("copy");
                                    document.body.removeChild(input);
                                    showCopied();
                                } catch (e) {
                                    if (window.autocentError) window.autocentError(e, { source: "sponsor_clipboard" });
                                }
                            }

                            function showCopied() {
                                if (btn) {
                                    var orig = btn.innerText;
                                    btn.innerText = "Copied!";
                                    btn.classList.add("copied");
                                    setTimeout(function() {
                                        btn.innerText = orig;
                                        btn.classList.remove("copied");
                                    }, 2000);
                                }
                                if (toast) {
                                    toast.classList.add("show");
                                    setTimeout(function() { toast.classList.remove("show"); }, 2500);
                                }
                            }
                        }
                        """.trimIndent()
                    }
                }
                script(src = "/static/js/qrcode.min.js") {}
                script {
                    unsafe {
                        +"""
                        document.addEventListener("DOMContentLoaded", function() {
                            var container = document.getElementById("qrcode-canvas-wrap");
                            if (container && typeof QRCode !== "undefined") {
                                try {
                                    new QRCode(container, {
                                        text: "$UPI_URI",
                                        width: 220,
                                        height: 220,
                                        colorDark: "#000000",
                                        colorLight: "#ffffff",
                                        correctLevel: QRCode.CorrectLevel.M
                                    });
                                } catch (e) {
                                    if (window.autocentError) window.autocentError(e, { source: "sponsor_qr" });
                                }
                            } else if (container && window.autocentError) {
                                window.autocentError(new Error("QRCode library failed to load"), { source: "sponsor_qr" });
                            }
                        });
                        """.trimIndent()
                    }
                }

                siteFooter()
            }
        }
    }

    private val sponsorStyles = """
        .support-wrap { max-width: 780px; margin: 0 auto; padding: 12px 24px 80px; }
        .support-hero {
          padding: 40px 36px; margin: 8px 0 28px; border-radius: 28px;
          background:
            radial-gradient(600px 320px at 10% 0%, rgba(16, 185, 129, 0.22), transparent 65%),
            radial-gradient(480px 300px at 90% 100%, rgba(56, 189, 248, 0.14), transparent 65%),
            var(--surface);
          border: 1px solid var(--line);
          box-shadow: 0 28px 64px -32px rgba(0,0,0,.85), inset 0 1px 0 rgba(255,255,255,.08);
          text-align: center;
        }
        .support-hero h1 {
          font-size: clamp(34px, 4.5vw, 52px); line-height: 1.08; letter-spacing: -.035em;
          font-weight: 800; margin: 0 0 14px;
          background: linear-gradient(135deg, #ECFDF5 30%, #6EE7B7 76%, #2DD4BF 100%);
          -webkit-background-clip: text; -webkit-text-fill-color: transparent; background-clip: text;
        }
        .support-lede { font-size: 18.5px; line-height: 1.6; color: #BFD2CB; margin: 0 auto; max-width: 52ch; }

        .support-card {
          background: var(--surface); border: 1px solid var(--line-soft);
          border-radius: 24px; padding: 36px;
          box-shadow: 0 24px 56px -28px rgba(0,0,0,.6);
          display: flex; flex-direction: column; gap: 28px;
        }
        .support-section { display: flex; flex-direction: column; align-items: center; text-align: center; }
        .support-badge {
          font-family: var(--mono); font-size: 12px; letter-spacing: .08em; text-transform: uppercase;
          color: var(--blue); background: var(--accent-glow); padding: 4px 12px; border-radius: 999px;
          border: 1px solid var(--line); margin-bottom: 12px;
        }
        .support-section h2 { font-size: 24px; font-weight: 800; margin: 0 0 8px; color: var(--text); }
        .support-section p { font-size: 15.5px; color: var(--muted); margin: 0 0 18px; max-width: 44ch; line-height: 1.5; }

        .qr-container { display: flex; justify-content: center; margin-top: 6px; }
        .qr-frame {
          padding: 16px; background: #FFFFFF; border-radius: 16px;
          box-shadow: 0 12px 32px rgba(0,0,0,.35), inset 0 0 0 1px rgba(0,0,0,.08);
          display: inline-block;
        }
        .qr-frame img, .qr-frame canvas { display: block; width: 220px; height: 220px; }

        .support-divider { border: none; height: 1px; background: var(--line-soft); margin: 0; width: 100%; }

        .upi-box {
          display: flex; align-items: center; justify-content: space-between; gap: 16px;
          background: var(--surface-2); border: 1px solid var(--line);
          border-radius: 16px; padding: 16px 20px; width: 100%; max-width: 480px;
        }
        .upi-details { text-align: left; }
        .upi-id-text { font-family: var(--mono); font-size: 19px; font-weight: 600; color: var(--text); letter-spacing: 0.02em; }
        .upi-name-text { font-size: 13.5px; color: var(--muted); margin-top: 2px; }
        .copy-btn { font-size: 14.5px; padding: 10px 18px; border-radius: 12px; white-space: nowrap; cursor: pointer; }
        .copy-btn.copied { background: var(--blue); color: #000; border-color: var(--blue); }

        .copy-toast {
          margin-top: 10px; font-size: 13.5px; color: var(--blue); font-weight: 600;
          opacity: 0; transform: translateY(-4px); transition: opacity .2s, transform .2s;
        }
        .copy-toast.show { opacity: 1; transform: translateY(0); }

        .tap-to-pay-btn {
          display: inline-flex; align-items: center; justify-content: center; gap: 10px;
          padding: 14px 32px; font-size: 17px; font-weight: 700; border-radius: 14px;
          background: var(--blue); color: #051A13; text-decoration: none;
          box-shadow: 0 12px 28px -8px rgba(52, 211, 153, 0.45);
          transition: transform .18s, box-shadow .18s, background .18s;
        }
        .tap-to-pay-btn:hover {
          transform: translateY(-2px);
          box-shadow: 0 16px 36px -8px rgba(52, 211, 153, 0.6);
          background: #34D399; color: #051A13;
        }

        @media (max-width: 600px) {
          .support-wrap { padding: 8px 16px 56px; }
          .support-hero { padding: 28px 20px; }
          .support-card { padding: 24px 18px; gap: 24px; }
          .upi-box { flex-direction: column; text-align: center; gap: 12px; }
          .upi-details { text-align: center; }
          .copy-btn { width: 100%; }
          .tap-to-pay-btn { width: 100%; }
        }

        [data-theme="light"] .support-hero {
          background:
            radial-gradient(600px 320px at 10% 0%, rgba(16, 185, 129, 0.12), transparent 65%),
            radial-gradient(480px 300px at 90% 100%, rgba(56, 189, 248, 0.08), transparent 65%),
            var(--surface-solid);
          border-color: var(--line);
          box-shadow: 0 16px 48px -20px rgba(0,0,0,.08);
        }
        [data-theme="light"] .support-hero h1 {
          background: linear-gradient(135deg, #064E3B 30%, #059669 76%, #0D9488 100%);
          -webkit-background-clip: text; -webkit-text-fill-color: transparent; background-clip: text;
        }
        [data-theme="light"] .support-lede { color: #2C4A3F; }
        [data-theme="light"] .support-card {
          background: var(--surface-solid); border-color: var(--line-soft);
          box-shadow: 0 4px 16px -4px rgba(0,0,0,.04);
        }
        [data-theme="light"] .upi-details .upi-name-text { color: #2C4A3F; }
        [data-theme="light"] .tap-to-pay-btn {
          color: #FFFFFF; background: var(--blue);
        }
        [data-theme="light"] .tap-to-pay-btn:hover {
          color: #FFFFFF; background: #047857;
        }
        [data-theme="light"] .copy-btn {
          color: #FFFFFF; background: var(--blue); border-color: var(--blue);
        }
        [data-theme="light"] .copy-btn:hover {
          color: #FFFFFF; background: #047857; border-color: #047857;
        }
        [data-theme="light"] .copy-btn.copied {
          color: #FFFFFF; background: #047857; border-color: #047857;
        }
    """
}
