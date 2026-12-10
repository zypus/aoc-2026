import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTestLong(1, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart1.readText().trim().toLong(),
        TestUtils.resourceReader("example2").readText() to 50104L,
        TestUtils.resourceReader("example3").readText() to 1853455L,
    ), ::part1)

    @Test
    fun part2() = TestUtils.runAocTest(2, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart2.readText().trim().toInt()
    ), ::part2)

}