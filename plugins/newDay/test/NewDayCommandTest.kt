package newday

import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewDayCommandTest {
    @Test
    fun `command is repeatable and generated day is discoverable`() {
        val sourceRoot = generateSequence(Path.of(System.getProperty("user.dir")).toAbsolutePath()) { it.parent }
            .first { Files.exists(it.resolve("kotlin.bat")) && Files.exists(it.resolve("plugins/newDay/plugin.yaml")) }
        val temporaryDirectory = Files.createTempDirectory("new-day-command-test")
        try {
            val root = temporaryDirectory.resolve("aoc-2026")
            Files.createDirectories(root.resolve("plugins"))
            sourceRoot.resolve("plugins/newDay").toFile().copyRecursively(root.resolve("plugins/newDay").toFile())
            sourceRoot.resolve("module.yaml").toFile().copyTo(root.resolve("module.yaml").toFile())
            sourceRoot.resolve("shared").toFile().copyRecursively(root.resolve("shared").toFile())
            sourceRoot.resolve("sharedTest").toFile().copyRecursively(root.resolve("sharedTest").toFile())
            Files.writeString(root.resolve("project.yaml"), """
                modules:
                  - //plugins/newDay
                  - //shared
                  - //sharedTest
                  - days/*
                plugins:
                  - //plugins/newDay
            """.trimIndent())

            repeat(2) {
                val (exitCode, output) = runCommand(sourceRoot, root, "do", "newDay")
                assertTrue(exitCode != 0, output)
                assertTrue(output.contains("Template directory not found"), output)
            }

            sourceRoot.resolve("days/day00").toFile().copyRecursively(root.resolve("days/day00").toFile())
            repeat(2) { index ->
                val (exitCode, output) = runCommand(sourceRoot, root, "do", "newDay")
                assertEquals(0, exitCode, output)
                val day = "day${(index + 1).toString().padStart(2, '0')}"
                assertTrue(Files.exists(root.resolve("days/$day/module.yaml")), output)
            }
            val (exitCode, output) = runCommand(sourceRoot, root, "show", "modules", "--format=plain")
            assertEquals(0, exitCode, output)
            assertTrue(output.contains("day01"), output)
        } finally {
            temporaryDirectory.toFile().deleteRecursively()
        }
    }

    private fun runCommand(sourceRoot: Path, projectRoot: Path, vararg arguments: String): Pair<Int, String> {
        val isWindows = System.getProperty("os.name").startsWith("Windows", ignoreCase = true)
        val wrapper = sourceRoot.resolve(if (isWindows) "kotlin.bat" else "kotlin").toString()
        val command = if (isWindows) listOf("cmd.exe", "/c", wrapper) else listOf(wrapper)
        val outputFile = Files.createTempFile(projectRoot, "command-output", ".txt")
        val builder = ProcessBuilder(command + arguments + "--project-dir=$projectRoot")
            .directory(sourceRoot.toFile())
            .redirectErrorStream(true)
            .redirectOutput(outputFile.toFile())
        if (Files.exists(projectRoot.resolve("days/day00"))) {
            val javaOptions = builder.environment()["JAVA_TOOL_OPTIONS"].orEmpty()
            builder.environment()["JAVA_TOOL_OPTIONS"] = "$javaOptions -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=1"
        }
        val process = builder.start()
        if (!process.waitFor(120, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("Command timed out: ${Files.readString(outputFile)}")
        }
        return process.exitValue() to Files.readString(outputFile)
    }
}