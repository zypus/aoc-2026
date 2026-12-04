import kotlin.test.Test

class Test {

    @Test
    fun part1() = TestUtils.runAocTest(
        1, mapOf(
            "rgbrgbrgbr" to 3,
            "?rv" to 2,
            "o??v???y" to 5,
            "??bg?v??" to 4,
            "??b?????" to 1,
            "???" to 1,
        ), ::part1
    )

    @Test
    fun part2() = TestUtils.runAocTest(
        2, mapOf(
            """
                rro??
                ?g
                ?g???
                ??r?????
                ??g?
                ??
                yy?v?o
                ???v
                b?g??
                ?y??v?or
                ????r?o
                ??
                ?????
                ?r??v?r
            """.trimIndent() to 16
        ), ::part2
    )

}