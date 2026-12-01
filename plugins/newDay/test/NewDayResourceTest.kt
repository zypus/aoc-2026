package newday

import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewDayResourceTest {
    @Test
    fun `first article example preserves lines and decodes entities while finding its answer`() = withProjectRoot { root ->
        createTemplate(root)
        val html = """
            |<main>
            |  <article class="day-desc">
            |    <p>The answer is <code>42</code>.</p>
            |    <pre><code>first &amp; line
            |second line
            |</code></pre>
            |    <pre><code>ignored example</code></pre>
            |  </article>
            |  <article class="day-desc">
            |    <p>The answer is 99.</p>
            |    <pre><code>later article</code></pre>
            |  </article>
            |</main>
        """.trimMargin()

        HttpFixtureServer { it.respond(body = html) }.use { fixture ->
            prepareNewDay(root, "3", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("first & line\nsecond line", readResource(root, "example.txt"))
        assertEquals("42", readResource(root, "example_expected_part1.txt"))
        assertEquals("", readResource(root, "example_expected_part2.txt"))
    }

    @Test
    fun `ambiguous numeric answers are left empty`() = withProjectRoot { root ->
        createTemplate(root)
        val messages = HttpFixtureServer { exchange ->
            exchange.respond(body = """
                <article class="day-desc">
                  <p>The answer is 42.</p><p>The answer is 43.</p>
                  <pre><code>sample</code></pre>
                </article>
            """.trimIndent())
        }.use { fixture ->
            prepareNewDay(root, "4", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "example_expected_part1.txt"))
        assertTrue(messages.any { it.contains("could not be identified unambiguously", ignoreCase = true) })
    }

    @Test
    fun `missing article example is left empty with manual completion guidance`() = withProjectRoot { root ->
        createTemplate(root)
        val messages = HttpFixtureServer { exchange ->
            exchange.respond(body = "<article class=\"day-desc\"><p>No example yet.</p></article>")
        }.use { fixture ->
            prepareNewDay(root, "5", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "example.txt"))
        assertEquals("", readResource(root, "example_expected_part1.txt"))
        assertTrue(messages.any { it.contains("example", ignoreCase = true) && it.contains("manually", ignoreCase = true) })
    }

    @Test
    fun `page without a puzzle article leaves example resources empty`() = withProjectRoot { root ->
        createTemplate(root)
        val messages = HttpFixtureServer { exchange ->
            exchange.respond(body = "<main><p>Not a puzzle article</p></main>")
        }.use { fixture ->
            prepareNewDay(root, "13", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "example.txt"))
        assertEquals("", readResource(root, "example_expected_part1.txt"))
        assertTrue(messages.any { it.contains("example", ignoreCase = true) })
    }

    @Test
    fun `input request uses trimmed session cookie and writes successful input`() = withProjectRoot { root ->
        createTemplate(root)
        Files.writeString(root.resolve(".session"), "  fixture-token  \r\n")
        val cookies = mutableMapOf<String, String?>()
        HttpFixtureServer { exchange ->
            val path = exchange.requestURI.path
            cookies[path] = exchange.requestHeaders.getFirst("Cookie")
            if (path.endsWith("/input")) {
                exchange.respond(body = "personal input\n", contentType = "text/plain")
            } else {
                exchange.respond(body = validPuzzlePage())
            }
        }.use { fixture ->
            val messages = prepareNewDay(root, "6", fixture.baseUri, Duration.ofSeconds(2))

            assertEquals(null, cookies["/2026/day/6"])
            assertEquals("session=fixture-token", cookies["/2026/day/6/input"])
            assertEquals("personal input\n", readResource(root, "input.txt"))
            assertFalse(messages.joinToString("\n").contains("fixture-token"))
        }
    }

    @Test
    fun `missing and blank session files skip personal input download`() {
        listOf(null, " \t\r\n ").forEach { sessionContents ->
            withProjectRoot { root ->
                createTemplate(root)
                if (sessionContents != null) Files.writeString(root.resolve(".session"), sessionContents)
                val requestedPaths = mutableListOf<String>()
                val messages = HttpFixtureServer { exchange ->
                    requestedPaths += exchange.requestURI.path
                    exchange.respond(body = validPuzzlePage())
                }.use { fixture ->
                    prepareNewDay(root, "7", fixture.baseUri, Duration.ofSeconds(2))
                }

                assertFalse(requestedPaths.any { it.endsWith("/input") })
                assertEquals("", readResource(root, "input.txt"))
                assertTrue(messages.any { it.contains(".session", ignoreCase = true) })
            }
        }
    }

    @Test
    fun `invalid session cookie value is not sent or reported`() = withProjectRoot { root ->
        createTemplate(root)
        Files.writeString(root.resolve(".session"), "fixture token")
        val requestedPaths = mutableListOf<String>()
        val messages = HttpFixtureServer { exchange ->
            requestedPaths += exchange.requestURI.path
            exchange.respond(body = validPuzzlePage())
        }.use { fixture ->
            prepareNewDay(root, "8", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertFalse(requestedPaths.any { it.endsWith("/input") })
        assertEquals("", readResource(root, "input.txt"))
        assertTrue(messages.any { it.contains("invalid", ignoreCase = true) })
        assertFalse(messages.joinToString("\n").contains("fixture token"))
    }

    @Test
    fun `HTTP error page is not persisted as puzzle example`() = withProjectRoot { root ->
        createTemplate(root)
        val messages = HttpFixtureServer { exchange ->
            exchange.respond("private error page", status = 503)
        }.use { fixture ->
            prepareNewDay(root, "9", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "example.txt"))
        assertEquals("", readResource(root, "example_expected_part1.txt"))
        assertFalse(readResource(root, "example.txt").contains("private error page"))
        assertTrue(messages.any { it.contains("503") })
    }

    @Test
    fun `HTTP error and HTML input responses leave input empty without exposing session`() = withProjectRoot { root ->
        createTemplate(root)
        Files.writeString(root.resolve(".session"), "fixture-token")
        val messages = HttpFixtureServer { exchange ->
            if (exchange.requestURI.path.endsWith("/input")) {
                exchange.respond("login page with fixture-token", status = 403)
            } else {
                exchange.respond(body = validPuzzlePage())
            }
        }.use { fixture ->
            prepareNewDay(root, "10", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "input.txt"))
        assertFalse(messages.joinToString("\n").contains("fixture-token"))
        assertFalse(messages.joinToString("\n").contains("login page"))
        assertTrue(messages.any { it.contains("403") })
    }

    @Test
    fun `HTML response from successful input endpoint is not persisted`() = withProjectRoot { root ->
        createTemplate(root)
        Files.writeString(root.resolve(".session"), "fixture-token")
        val messages = HttpFixtureServer { exchange ->
            if (exchange.requestURI.path.endsWith("/input")) {
                exchange.respond("<html>login required</html>", contentType = "text/html; charset=utf-8")
            } else {
                exchange.respond(body = validPuzzlePage())
            }
        }.use { fixture ->
            prepareNewDay(root, "11", fixture.baseUri, Duration.ofSeconds(2))
        }

        assertEquals("", readResource(root, "input.txt"))
        assertFalse(messages.joinToString("\n").contains("login required"))
        assertFalse(messages.joinToString("\n").contains("fixture-token"))
        assertTrue(messages.any { it.contains("HTML", ignoreCase = true) })
    }

    @Test
    fun `timed out input request leaves resource empty and reports timeout`() = withProjectRoot { root ->
        createTemplate(root)
        Files.writeString(root.resolve(".session"), "fixture-token")
        val messages = HttpFixtureServer { exchange ->
            if (exchange.requestURI.path.endsWith("/input")) {
                Thread.sleep(400)
                exchange.respond("personal input", contentType = "text/plain")
            } else {
                exchange.respond(body = validPuzzlePage())
            }
        }.use { fixture ->
            prepareNewDay(root, "12", fixture.baseUri, Duration.ofMillis(80))
        }

        assertEquals("", readResource(root, "input.txt"))
        assertTrue(messages.any { it.contains("timed out", ignoreCase = true) })
        assertFalse(messages.joinToString("\n").contains("fixture-token"))
    }

    private fun withProjectRoot(action: (Path) -> Unit) {
        val temporaryDirectory = Files.createTempDirectory("new-day-resource-test")
        try {
            val projectRoot = temporaryDirectory.resolve("aoc-2026")
            Files.createDirectories(projectRoot)
            action(projectRoot)
        } finally {
            temporaryDirectory.toFile().deleteRecursively()
        }
    }

    private fun createTemplate(projectRoot: Path) {
        val resources = projectRoot.resolve("days/day00/testResources")
        Files.createDirectories(resources)
        listOf("example.txt", "example_expected_part1.txt", "example_expected_part2.txt").forEach {
            Files.writeString(resources.resolve(it), "placeholder")
        }
        Files.writeString(resources.resolve("input.txt"), "0")
    }

    private fun readResource(projectRoot: Path, name: String): String = Files.list(projectRoot.resolve("days")).use { days ->
        val generatedDay = days
            .filter { it.fileName.toString().startsWith("day") && it.fileName.toString() != "day00" }
            .findFirst()
            .orElseThrow()
        Files.readString(generatedDay.resolve("testResources").resolve(name))
    }

    private fun validPuzzlePage(): String = """
        <article class="day-desc">
          <p>The answer is 42.</p>
          <pre><code>example input</code></pre>
        </article>
    """.trimIndent()
}
