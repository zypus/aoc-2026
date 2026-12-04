// https://adventofcode.com/2026/day/3

data class Square(
    val topLeft: Vector2,
    val topRight: Vector2,
    val bottomLeft: Vector2,
    val bottomRight: Vector2,
)

fun part1(input: List<String>): Int? {
    val grid = Grid(input.map {
        it.map { c -> c == '#' }
    })
    val trees = grid.mapEachCell { pos, cell -> pos to cell }.filter { it.second }.map { it.first }
    val byCol = trees.groupBy { it.x }
    val byRow = trees.groupBy { it.y }
    val squares = trees.flatMap { tree ->
        val topRightCornerCandidate = byRow[tree.y]!!.filter { it.x > tree.x }
        topRightCornerCandidate.flatMap { topRight ->
            val width = topRight.x - tree.x
            val bottomRightCornerCandidate = byCol[topRight.x]!!.filter { it.y > topRight.y && (it.y - tree.y == width) }
            bottomRightCornerCandidate.flatMap { bottomRight ->
                val bottomLeftCornerCandidate = byRow[bottomRight.y]!!.filter { it.x < bottomRight.x && it.x == tree.x }
                bottomLeftCornerCandidate.map { bottomLeft ->
                    Square(tree, topRight, bottomLeft, bottomRight)
                }
            }
        }
    }
    return squares.size
}

fun part2(input: List<String>): Int {
    val grid = Grid(input.map {
        it.map { c -> c == '#' }
    })
    val trees = grid.mapEachCell { pos, cell -> pos to cell }.filter { it.second }.map { it.first }

    // any tree pairs, where the left tree is to the left and higher or equal to the right tree
    val pairs = trees.flatMap { left ->
        trees.filter { right ->
            left.x < right.x && left.y <= right.y
        }.map {
            left to it
        }
    }

    // lets check for each pair if the two other trees exist to form a square
    val squares = pairs.filter { (left, right) ->
        val delta = right - left
        val rotated = Vector2(-delta.y, delta.x)
        val expectedBottomRight = right + rotated
        val expectedBottomLeft = left + rotated
        grid.getOrNull(expectedBottomRight) == true && grid.getOrNull(expectedBottomLeft) == true
    }

    return squares.size
}

