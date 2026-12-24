import com.example.configureRouting
import com.example.ui.SponsorViews
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SponsorRouteTest {
    @Test
    fun `sponsor page loads with UPI QR code, copyable UPI ID, and mobile tap to pay link`() = testApplication {
        application { configureRouting() }

        val response = client.get("/sponsor")
        assertEquals(HttpStatusCode.OK, response.status)

        val html = response.bodyAsText()
        assertTrue(html.contains("paresh996@ybl"), "sponsor page should contain UPI ID paresh996@ybl")
        assertTrue(html.contains("Paresh Kalinani"), "sponsor page should contain payee name Paresh Kalinani")
        assertTrue(
            html.contains("upi://pay?pa=paresh996@ybl&amp;pn=Paresh%20Kalinani&amp;cu=INR") ||
                html.contains("upi://pay?pa=paresh996@ybl&pn=Paresh%20Kalinani&cu=INR"),
            "sponsor page should contain mobile tap-to-pay URI"
        )
        assertTrue(html.contains("qrcode-canvas-wrap"), "sponsor page should contain QR code element wrap")
        assertTrue(html.contains("qrcode.min.js"), "sponsor page should load qrcode.min.js")
        assertTrue(html.contains("copy-upi-btn"), "sponsor page should contain copy button")
    }
}
