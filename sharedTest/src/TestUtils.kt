import java.io.BufferedReader
import java.io.InputStream

object TestUtils {

    val example by lazy { resourceReader("example").readText() }
    val exampleExpectedPart1 by lazy { resourceReader("example_expected_part1") }
    val exampleExpectedPart2 by lazy { resourceReader("example_expected_part2") }
    val input by lazy { readInput("input") }

    fun getExpected(part: Int): BufferedReader {
        return resourceReader("example_expected_part$part")
    }

    fun resourceReader(name: String): BufferedReader {
        return this::class.java.getResourceAsStream("/$name.txt")!!.bufferedReader()
    }

    fun readInput(name: String): List<String> {
        return resourceReader(name).readLines()
    }

    fun <T> processInput(name: String, block: (input: Sequence<String>) -> T): T {
        return resourceReader(name).useLines {
            block(it)
        }
    }

    fun check(actual: Int, expected: Int, message: (() -> String)? = null) {
        if (actual != expected) {
            if (message != null) {
                println(message())
            }
            throw RuntimeException("Expected $expected, got $actual")
        }
    }
    fun check(actual: Long, expected: Long, message: (() -> String)? = null) {
        if (actual != expected) {
            if (message != null) {
                println(message())
            }
            throw RuntimeException("Expected $expected, got $actual")
        }
    }
    fun check(actual: String, expected: String, message: (() -> String)? = null) {
        if (actual != expected) {
            if (message != null) {
                println(message())
            }
            throw RuntimeException("Expected $expected, got $actual")
        }
    }

    fun runAocTest(part: Int, examples: Map<String, Int>, solution: (input: List<String>) -> Int?) {
        examples.forEach { (input, expected) ->
            val actual = solution(input.lines()) ?: throw IllegalStateException("Not attempted part$part yet")
            check(actual, expected) {
                input
            }
        }
        println("==========")
        println("Part $part:")
        println(solution(input))
        println()
    }

    fun runAocTestLong(part: Int, examples: Map<String, Long>, solution: (input: List<String>) -> Long?) {
        examples.forEach { (input, expected) ->
            val actual = solution(input.lines()) ?: throw IllegalStateException("Not attempted part$part yet")
            check(actual, expected) {
                input
            }
        }
        println("==========")
        println("Part $part:")
        println(solution(input))
        println()
    }

    fun runAocTestString(part: Int, examples: Map<String, String>, solution: (input: List<String>) -> String?) {
        examples.forEach { (input, expected) ->
            val actual = solution(input.lines()) ?: throw IllegalStateException("Not attempted part$part yet")
            check(actual, expected) {
                input
            }
        }
        println("==========")
        println("Part $part:")
        println(solution(input))
        println()
    }

}