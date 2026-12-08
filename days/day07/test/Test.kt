import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTestString(1, mapOf(
        TestUtils.example to TestUtils.exampleExpectedPart1.readText().trim()
    ), ::part1)

    @Test
    fun part2() = TestUtils.runAocTestString(2, emptyMap(), ::part2)

}