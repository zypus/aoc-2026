import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTest(1, mapOf(
        "obbvb" to 16,
        "roygbv" to 11,
        "vbgyor" to 30,
        "vvvvvv" to 35
    ), ::part1)

    @Test
    fun part2() = TestUtils.runAocTest(2, mapOf(
        "rybryb" to 32,
        "vrvbvg" to 33,
        "groovyyoyo" to 55,
        "roygbvroygbvroygbv" to 103
    ), ::part2)

}