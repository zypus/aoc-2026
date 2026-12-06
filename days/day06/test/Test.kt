import TestUtils.input
import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTest(1, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart1.readText().trim().toInt()
    ), ::part1)

    @Test
    fun part2() {
        val example = TestUtils.example
        val exampleExpectedPart2 = TestUtils.exampleExpectedPart2.readText().trim()
        check(part2Core(example.lines(), mapOf(
            1 to Vector2(11,20),
            2 to Vector2(10,22),
            3 to Vector2(12,20),
        ), 7) == exampleExpectedPart2)

        println("==========")
        println("Part 2:")
        println(part2Core(TestUtils.input, mapOf(
            1 to Vector2(47,30),
            2 to Vector2(29,59),
            3 to Vector2(56,35),
        ), 2026))
        println()
    }

}