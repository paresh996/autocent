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

    @Test
    fun testRoot() = testApplication {
        environment {
            config = config.mergeWith(MapApplicationConfig(
                "postgres.url" to "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
                "postgres.user" to "root",
                "postgres.password" to ""
            ))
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
    }

}
