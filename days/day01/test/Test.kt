import kotlin.test.Test

class Test {

    val example by lazy { TestUtils.readInput("example") }
    val exampleExpectedPart1 by lazy { TestUtils.resourceReader("example_expected_part1") }
    val exampleExpectedPart2 by lazy { TestUtils.resourceReader("example_expected_part2") }
    val input by lazy { TestUtils.readInput("input") }

    @Test
    fun part1() {
        val exampleAnswer = part1(example) ?: throw IllegalStateException("Not attempted part1 yet")
        TestUtils.check(exampleAnswer, exampleExpectedPart1.readText().trim().toInt())
        println("==========")
        println("Part 1 - Answer:")
        println()
        part1(input).println()
    }

    @Test
    fun part2() {
        val exampleAnswer = part2(example) ?: throw IllegalStateException("Not attempted part2 yet")
        TestUtils.check(exampleAnswer, exampleExpectedPart2.readText().trim().toInt())
        println("==========")
        println("Part 2 - Answer:")
        println()
        part2(input).println()
    }

}