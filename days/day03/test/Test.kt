import kotlin.test.Test


class Test {

    @Test
    fun part1() = TestUtils.runAocTest(1, examples, ::part1)

    @Test
    fun part2() = TestUtils.runAocTest(2, examplesPart2, ::part2)

}


val examples = mapOf(
    """
        #...#
        .....
        .....
        .....
        #...#
    """.trimIndent() to 1,
    """
        .#..#
        .....
        .....
        .#..#
        .....
    """.trimIndent() to 1,
    """
        .....
        .....
        .##..
        .##..
        .....
    """.trimIndent() to 1,
    """
        #.###
        .##.#
        ##.##
        .#.#.
        .##.#
    """.trimIndent() to 1,
    """
        #..#
        .##.
        .##.
        #..#
    """.trimIndent() to 2,
    """
        #...#
        .....
        ..#.#
        .....
        #.#.#
    """.trimIndent() to 2,
    """
        #...#..
        .......
        ..#...#
        .......
        #...#..
        .......
        ..#...#
    """.trimIndent() to 2,
    """
        .##..
        .##.#
        .....
        #.##.
        ..##.
    """.trimIndent() to 2,
    """
        #.#.#
        .....
        #.#.#
        .....
        #.#.#
    """.trimIndent() to 5,
    """
        #####
        #####
        #####
        #####
        #####
    """.trimIndent() to 30,
)

val examplesPart2 = mapOf(
    """
        #...#
        .....
        .....
        .....
        #...#
    """.trimIndent() to 1,
    """
        ..#..
        .....
        #...#
        .....
        ..#..
    """.trimIndent() to 1,
    """
        ....#..
        .......
        #......
        .......
        ......#
        .......
        ..#....
    """.trimIndent() to 1,
    """
        #..#..#
        .......
        .......
        #..#..#
        .......
        .......
        #..#..#
    """.trimIndent() to 6,
    """
        ..#....
        ....#..
        .#....#
        ...#...
        #....#.
        ..#....
        ....#..
    """.trimIndent() to 6,
    """
        #.###
        .##.#
        ##.##
        .#.#.
        .##.#
    """.trimIndent() to 5,
    """
        #######
        #######
        #######
        #######
        #######
        #######
        #######
    """.trimIndent() to 196,
)
