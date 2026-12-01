package newday

import org.jsoup.Jsoup
import org.jetbrains.amper.plugins.TaskAction
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.time.Duration

@TaskAction
@Suppress("unused")
fun createNewDay(projectRoot: String) {
    prepareNewDay(Path.of(projectRoot), null).forEach(::println)
}

fun prepareNewDay(
    projectRoot: Path,
    dayValue: String?,
    baseUri: URI = URI.create("https://adventofcode.com/"),
    requestTimeout: Duration = Duration.ofSeconds(15),
): List<String> {
    val normalizedRoot = projectRoot.toAbsolutePath().normalize()
    val rootName = normalizedRoot.fileName?.toString()
    require(rootName != null && Regex("aoc-\\d{4}").matches(rootName)) {
        "Project root directory must be named aoc-<year> (for example, aoc-2026)."
    }

    val year = rootName.removePrefix("aoc-").toInt()
    val daysDirectory = normalizedRoot.resolve("days")
    val day = if (dayValue == null) {
        (1..25).firstOrNull {
            !Files.exists(daysDirectory.resolve("day${it.toString().padStart(2, '0')}"), LinkOption.NOFOLLOW_LINKS)
        } ?: throw IllegalStateException("All 25 Advent of Code days already exist.")
    } else {
        dayValue.trim().toIntOrNull()?.takeIf { it in 1..25 }
            ?: throw IllegalArgumentException("Day must be an integer from 1 to 25.")
    }
    val templateDirectory = daysDirectory.resolve("day00")
    val destination = daysDirectory.resolve("day${day.toString().padStart(2, '0')}")

    if (Files.exists(destination, LinkOption.NOFOLLOW_LINKS)) {
        throw IllegalStateException("Day $day already exists at $destination; it was not changed.")
    }
    if (!Files.isDirectory(templateDirectory)) {
        throw IllegalStateException("Template directory not found: $templateDirectory")
    }

    val templateResources = templateDirectory.resolve("testResources")
    if (!Files.isDirectory(templateResources)) {
        throw IllegalStateException("Template testResources directory not found: $templateResources")
    }
    val missingResources = REQUIRED_TEMPLATE_RESOURCES.filterNot {
        Files.isRegularFile(templateResources.resolve(it))
    }
    if (missingResources.isNotEmpty()) {
        throw IllegalStateException("Template testResources is missing: ${missingResources.joinToString()}")
    }

    templateDirectory.toFile().copyRecursively(destination.toFile(), overwrite = false)

    val solutionFile = destination.resolve("src/Solution.kt")
    if (Files.isRegularFile(solutionFile)) {
        val solution = Files.readString(solutionFile)
        if ("<link>" in solution) {
            Files.writeString(solutionFile, solution.replace("<link>", "https://adventofcode.com/$year/day/$day"))
        }
    }

    val copiedResources = destination.resolve("testResources")
    Files.walk(copiedResources).use { paths ->
        paths.filter { Files.isRegularFile(it) }
            .forEach { Files.write(it, byteArrayOf()) }
    }

    val messages = mutableListOf<String>()
    val httpClient = HttpClient.newBuilder()
        .connectTimeout(requestTimeout)
        .followRedirects(HttpClient.Redirect.NEVER)
        .build()
    val puzzleUri = baseUri.resolve("$year/day/$day")
    try {
        val puzzle = parsePuzzlePage(getPageContent(httpClient, puzzleUri, requestTimeout))
        if (puzzle.example == null) {
            messages += "Could not find the first puzzle example; example.txt was left empty for manual completion."
        } else {
            Files.writeString(copiedResources.resolve("example.txt"), puzzle.example)
        }
        if (puzzle.expectedPart1 == null) {
            messages += "The part-one example answer could not be identified unambiguously; enter it manually if known."
        } else {
            Files.writeString(copiedResources.resolve("example_expected_part1.txt"), puzzle.expectedPart1)
        }
    } catch (error: Exception) {
        messages += "Failed to fetch the puzzle page (${describeFailure(error)}); example resources were left empty for manual completion."
    }

    val sessionFile = normalizedRoot.resolve(".session")
    if (!Files.exists(sessionFile)) {
        messages += "No .session file found; personal input download was skipped."
    } else {
        val session = try {
            Files.readString(sessionFile).trim()
        } catch (error: Exception) {
            messages += "Could not read .session (${error.javaClass.simpleName}); input.txt was left empty."
            null
        }
        when {
            session == null -> Unit
            session.isEmpty() -> messages += "The .session file is empty; personal input download was skipped."
            !SESSION_VALUE.matches(session) -> messages += "The .session file contains an invalid cookie value; input download was skipped."
            else -> {
                try {
                    val input = downloadInputFile(
                        httpClient,
                        baseUri.resolve("$year/day/$day/input"),
                        session,
                        requestTimeout,
                    )
                    if (input.isBlank()) {
                        throw IOException("The input endpoint returned an empty response.")
                    }
                    Files.writeString(copiedResources.resolve("input.txt"), input)
                } catch (error: Exception) {
                    messages += "Failed to download personal input (${describeFailure(error)}); input.txt remains empty. Check .session and complete it manually if needed."
                }
            }
        }
    }

    messages += "Prepared day $day in ${destination.parent}."
    messages += "Puzzle instructions: ${baseUri.resolve("$year/day/$day")}"
    messages += "HappyKotlin!"
    return messages
}

private data class PuzzleExample(val example: String?, val expectedPart1: String?)

private val answerPattern = Regex("""(?i)\b(?:the\s+)?answer\s+(?:is|would\s+be|will\s+be|:)\s*([0-9]+)\b""")
private val SESSION_VALUE = Regex("[A-Za-z0-9_-]+")
private val REQUIRED_TEMPLATE_RESOURCES = listOf(
    "example.txt",
    "example_expected_part1.txt",
    "example_expected_part2.txt",
    "input.txt",
)

private fun parsePuzzlePage(html: String): PuzzleExample {
    val firstArticle = Jsoup.parse(html).selectFirst("article.day-desc")
        ?: return PuzzleExample(null, null)
    val example = firstArticle.selectFirst("pre > code")?.wholeText()?.trim('\r', '\n')?.takeIf { it.isNotEmpty() }
    val explanatoryText = firstArticle.clone().apply { select("pre").remove() }.text()
    val answers = answerPattern.findAll(explanatoryText)
        .map { it.groupValues[1] }
        .distinct()
        .toList()
    return PuzzleExample(example, answers.singleOrNull())
}

private fun getPageContent(client: HttpClient, uri: URI, timeout: Duration): String =
    sendGetRequest(client, uri, timeout).body().orEmpty()

private fun downloadInputFile(client: HttpClient, uri: URI, session: String, timeout: Duration): String {
    val response = sendGetRequest(client, uri, timeout, session)
    val contentType = response.headers().firstValue("Content-Type").orElse("")
    val content = response.body().orEmpty()
    if (contentType.orEmpty().contains("text/html", ignoreCase = true) || looksLikeHtml(content)) {
        throw InvalidInputResponse()
    }
    return content
}

private fun sendGetRequest(
    client: HttpClient,
    uri: URI,
    timeout: Duration,
    session: String? = null,
): HttpResponse<String> {
    val request = HttpRequest.newBuilder(uri)
        .timeout(timeout)
        .apply { if (session != null) header("Cookie", "session=$session") }
        .GET()
        .build()
    val response = client.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) {
        throw HttpStatusException(response.statusCode())
    }
    return response
}

private fun looksLikeHtml(content: String): Boolean {
    val trimmed = content.trimStart()
    return trimmed.startsWith("<!doctype html", ignoreCase = true) || trimmed.startsWith("<html", ignoreCase = true)
}

private fun describeFailure(error: Exception): String = when (error) {
    is HttpTimeoutException -> "request timed out"
    is HttpStatusException -> "Advent of Code returned HTTP ${error.statusCode}"
    is InvalidInputResponse -> "input endpoint returned an HTML page instead of puzzle input"
    else -> "request failed (${error.javaClass.simpleName})"
}

private class HttpStatusException(val statusCode: Int) : IOException()

private class InvalidInputResponse : IOException()
