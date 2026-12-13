import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTestLong(1, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart1.readText().trim().toLong()
    ), ::part1)

    @Test
    fun part2() = TestUtils.runAocTestLong(2, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart2.readText().trim().toLong()
    ), ::part2)

}