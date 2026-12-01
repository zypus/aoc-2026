package newday

import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewDayTest {
    @Test
    fun `valid day copies template unchanged and clears resource placeholders`() = withProjectRoot { projectRoot ->
        val template = projectRoot.resolve("days/day00")
        Files.createDirectories(template.resolve("src"))
        Files.createDirectories(template.resolve("test"))
        Files.createDirectories(template.resolve("testResources"))
        Files.writeString(template.resolve("module.yaml"), "product: jvm/app\n# day00\n")
        Files.writeString(template.resolve("src/Solution.kt"), "// <link>\nfun part1() = 1\n")
        Files.writeString(template.resolve("src/Day00.kt"), "fun solution() = \"day00\"\n")
        Files.writeString(template.resolve("test/Test.kt"), "class Day00Test\n")
        Files.writeString(template.resolve("testResources/example.txt"), "example placeholder\n")
        Files.writeString(template.resolve("testResources/example_expected_part1.txt"), "42\n")
        Files.writeString(template.resolve("testResources/example_expected_part2.txt"), "43\n")
        Files.writeString(template.resolve("testResources/input.txt"), "0")

        HttpFixtureServer { exchange ->
            exchange.respond(body = "<article class=\"day-desc\"></article>")
        }.use { fixture ->
            prepareNewDay(projectRoot, "3", fixture.baseUri, Duration.ofSeconds(2))
        }

        val generated = projectRoot.resolve("days/day03")
        assertEquals("product: jvm/app\n# day00\n", Files.readString(generated.resolve("module.yaml")))
        assertEquals("// https://adventofcode.com/2026/day/3\nfun part1() = 1\n", Files.readString(generated.resolve("src/Solution.kt")))
        assertEquals("// <link>\nfun part1() = 1\n", Files.readString(template.resolve("src/Solution.kt")))
        assertEquals("fun solution() = \"day00\"\n", Files.readString(generated.resolve("src/Day00.kt")))
        assertEquals("class Day00Test\n", Files.readString(generated.resolve("test/Test.kt")))
        assertFalse(Files.exists(generated.resolve("src/Day03.kt")))
        for (resource in listOf("example.txt", "example_expected_part1.txt", "example_expected_part2.txt", "input.txt")) {
            assertEquals("", Files.readString(generated.resolve("testResources/$resource")))
        }
    }

    @Test
    fun `day outside supported range is rejected before creating destination`() = withProjectRoot { projectRoot ->
        createTemplate(projectRoot)

        assertFailsWith<IllegalArgumentException> {
            prepareNewDay(projectRoot, "26")
        }

        assertFalse(Files.exists(projectRoot.resolve("days/day26")))
    }

    @Test
    fun `automatically selects the first missing day without touching existing days`() = withProjectRoot { projectRoot ->
        createTemplate(projectRoot)
        val existing = projectRoot.resolve("days/day01")
        Files.createDirectories(existing)
        Files.writeString(existing.resolve("keep.txt"), "keep me")
        Files.createDirectories(projectRoot.resolve("days/day03"))
        val paths = mutableListOf<String>()
        HttpFixtureServer { exchange ->
            paths += exchange.requestURI.path
            exchange.respond(body = "<article class=\"day-desc\"></article>")
        }.use { fixture ->
            prepareNewDay(projectRoot, null, fixture.baseUri, Duration.ofSeconds(2))
        }
        assertTrue(Files.exists(projectRoot.resolve("days/day02/testResources/input.txt")))
        assertEquals("// https://adventofcode.com/2026/day/2\nfun part1() = 1\n", Files.readString(projectRoot.resolve("days/day02/src/Solution.kt")))
        assertEquals("keep me", Files.readString(existing.resolve("keep.txt")))
        assertEquals(listOf("/2026/day/2"), paths)
    }

    @Test
    fun `all existing days fail without requesting the puzzle`() = withProjectRoot { projectRoot ->
        createTemplate(projectRoot)
        for (day in 1..25) Files.createDirectories(projectRoot.resolve("days/day${day.toString().padStart(2, '0')}"))
        val paths = mutableListOf<String>()
        HttpFixtureServer { exchange ->
            paths += exchange.requestURI.path
            exchange.respond(body = "")
        }.use { fixture ->
            val error = assertFailsWith<IllegalStateException> {
                prepareNewDay(projectRoot, null, fixture.baseUri, Duration.ofSeconds(2))
            }
            assertTrue(error.message.orEmpty().contains("25"))
        }
        assertTrue(paths.isEmpty())
    }

    @Test
    fun `project root must use the aoc year name`() = withProjectRoot("puzzles") { projectRoot ->
        assertFailsWith<IllegalArgumentException> {
            prepareNewDay(projectRoot, "1")
        }

        assertFalse(Files.exists(projectRoot.resolve("days/day01")))
    }

    @Test
    fun `missing template is reported without creating destination`() = withProjectRoot { projectRoot ->
        assertFailsWith<IllegalStateException> {
            prepareNewDay(projectRoot, "1")
        }

        assertFalse(Files.exists(projectRoot.resolve("days/day01")))
    }

    @Test
    fun `existing destination is not overwritten`() = withProjectRoot { projectRoot ->
        createTemplate(projectRoot)
        val destination = projectRoot.resolve("days/day03")
        Files.createDirectories(destination)
        Files.writeString(destination.resolve("keep.txt"), "keep me")
        val requestedPaths = mutableListOf<String>()

        HttpFixtureServer { exchange ->
            requestedPaths += exchange.requestURI.path
            exchange.respond(body = "<article class=\"day-desc\"></article>")
        }.use { fixture ->
            assertFailsWith<IllegalStateException> {
                prepareNewDay(projectRoot, "3", fixture.baseUri, Duration.ofSeconds(2))
            }
        }

        assertEquals("keep me", Files.readString(destination.resolve("keep.txt")))
        assertTrue(requestedPaths.isEmpty())
    }

    @Test
    fun `incomplete template resources are rejected before copying or networking`() = withProjectRoot { projectRoot ->
        val templateResources = projectRoot.resolve("days/day00/testResources")
        Files.createDirectories(templateResources)
        Files.writeString(templateResources.resolve("input.txt"), "0")
        val requestedPaths = mutableListOf<String>()

        HttpFixtureServer { exchange ->
            requestedPaths += exchange.requestURI.path
            exchange.respond(body = "<article class=\"day-desc\"></article>")
        }.use { fixture ->
            assertFailsWith<IllegalStateException> {
                prepareNewDay(projectRoot, "3", fixture.baseUri, Duration.ofSeconds(2))
            }
        }

        assertFalse(Files.exists(projectRoot.resolve("days/day03")))
        assertTrue(requestedPaths.isEmpty())
    }

    private fun createTemplate(projectRoot: Path) {
        val source = projectRoot.resolve("days/day00/src")
        Files.createDirectories(source)
        Files.writeString(source.resolve("Solution.kt"), "// <link>\nfun part1() = 1\n")
        val resources = projectRoot.resolve("days/day00/testResources")
        Files.createDirectories(resources)
        listOf("example.txt", "example_expected_part1.txt", "example_expected_part2.txt").forEach {
            Files.writeString(resources.resolve(it), "")
        }
        Files.writeString(resources.resolve("input.txt"), "0")
    }

    private fun withProjectRoot(name: String = "aoc-2026", action: (Path) -> Unit) {
        val temporaryDirectory = Files.createTempDirectory("new-day-test")
        try {
            val projectRoot = temporaryDirectory.resolve(name)
            Files.createDirectories(projectRoot)
            action(projectRoot)
        } finally {
            temporaryDirectory.toFile().deleteRecursively()
        }
    }
}
