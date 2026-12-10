// https://adventofcode.com/2026/day/9

fun part1(input: List<String>): Long {
    val grid = parseInput(input)
    printGrid(grid)
    val solved = collapseGrid(grid)
    printGrid(solved)
    return printTime(solved)
}

fun part2(input: List<String>): Int? {
    return null
}

fun collapseGrid(grid: Grid<Cell>): Grid<Cell> {
    var collapsed = true
    var newGrid = grid
    while (collapsed) {
        val result = collapseStep(newGrid)
        newGrid = result.first
        collapsed = result.second
//        printGrid(newGrid)
    }
    return newGrid
}

fun printTime(grid: Grid<Cell>): Long {
    val score = grid.mapEachCell { pos, cell ->
        val factor = 1 + 1000 * pos.x + pos.y
        if (cell is Cell.CollapsedCell) {
            cell.tile.printTime.toLong() * factor
        } else {
            0
        }
    }.sum()
    return score
}

fun collapseStep(grid: Grid<Cell>): Pair<Grid<Cell>, Boolean> {
    var collapsed = false
    val collapsedGrid = Grid(grid.mapEachCell({ pos, cell ->
        if (cell is Cell.AmbiguousCell) {
            if (cell.options.size == 0) {
                println(pos)
                printGrid(grid)
                throw IllegalStateException("No options for $pos")
            }
            if (cell.options.size > 1) {
                val potentialOptions = cell.options.filter { option ->
                    val directions = option.directions
                    directions.all { dir ->
                        grid.getOrNull(pos + dir)?.directions?.contains(-dir) ?: false
                    }
                }
                val enforcedOption = potentialOptions.firstOrNull { option ->
                    option.directions.all { dir ->
                        grid.getOrNull(pos + dir) is Cell.CollapsedCell
                    }
                }
                if (enforcedOption != null) {
                    collapsed = true
                    return@mapEachCell Cell.CollapsedCell(enforcedOption)
                }
                if (potentialOptions.size != cell.options.size) {
//                    println("$pos: ${cell.options} -> $validOptions")
                    collapsed = true
                    if (potentialOptions.size == 1) {
                        Cell.CollapsedCell(potentialOptions.first())
                    } else {
                        cell.copy(options = potentialOptions)
                    }
                } else {
                    cell
                }
            } else {
                collapsed = true
                Cell.CollapsedCell(cell.options.first())
            }
        } else {
            cell
        }
    }), grid.width)
    return collapsedGrid to collapsed
}

enum class Shape(val directions: Set<Vector2>, val printTime: Int) {
    VERTICAL(setOf(Vector2.UP, Vector2.DOWN),2),
    HORIZONTAL(setOf(Vector2.LEFT, Vector2.RIGHT), 3),
    RIGHT_DOWN(setOf(Vector2.RIGHT, Vector2.DOWN), 5),
    DOWN_LEFT(setOf(Vector2.DOWN, Vector2.LEFT), 7),
    TOP_RIGHT(setOf(Vector2.UP, Vector2.RIGHT), 11),
    LEFT_TOP(setOf(Vector2.LEFT, Vector2.UP), 13),
}

sealed interface Tile {

    val directions: Set<Vector2>
    val printTime: Int

    data object Obstruction : Tile {
        override val directions: Set<Vector2> = emptySet()
        override val printTime: Int = 0
    }

    data class Pipe(val shape: Shape) : Tile {
        override val directions: Set<Vector2> = shape.directions
        override val printTime: Int = shape.printTime
    }
}

sealed interface Cell {

    val directions: Set<Vector2>

    data class CollapsedCell(val tile: Tile) : Cell {
        override val directions: Set<Vector2> = tile.directions
    }

    data class AmbiguousCell(val options: List<Tile.Pipe>) : Cell {
        override val directions: Set<Vector2> = options.flatMap { it.directions }.toSet()
    }
}

fun parseInput(input: List<String>): Grid<Cell> {
    val width = input.first().length
    val height = input.size
    return Grid(input.mapIndexed { y, line ->
        line.mapIndexed { x, char ->
            when (char) {
                '.' -> Cell.AmbiguousCell(
                    listOfNotNull(
                        Tile.Pipe(Shape.TOP_RIGHT).takeUnless { y == 0 || x == width - 1 },
                        Tile.Pipe(Shape.RIGHT_DOWN).takeUnless { y == height - 1 || x == width - 1 },
                        Tile.Pipe(Shape.DOWN_LEFT).takeUnless { y == height - 1 || x == 0 },
                        Tile.Pipe(Shape.LEFT_TOP).takeUnless { y == 0 || x == 0 },
                        Tile.Pipe(Shape.VERTICAL).takeUnless { y == 0 || y == height - 1 },
                        Tile.Pipe(Shape.HORIZONTAL).takeUnless { x == 0 || x == width - 1 },
                    )
                )

                '#' -> Cell.CollapsedCell(Tile.Obstruction)
                '-' -> Cell.CollapsedCell(Tile.Pipe(Shape.HORIZONTAL))
                '|' -> Cell.CollapsedCell(Tile.Pipe(Shape.VERTICAL))
                'L' -> Cell.CollapsedCell(Tile.Pipe(Shape.TOP_RIGHT))
                'F' -> Cell.CollapsedCell(Tile.Pipe(Shape.RIGHT_DOWN))
                '7' -> Cell.CollapsedCell(Tile.Pipe(Shape.DOWN_LEFT))
                'J' -> Cell.CollapsedCell(Tile.Pipe(Shape.LEFT_TOP))
                else -> error("Invalid character: '$char'")
            }
        }
    })
}

fun printGrid(grid: Grid<Cell>) {
    grid.forEachRow { row ->
        row.forEach { cell ->
            when (cell) {
                is Cell.CollapsedCell -> print(tileToString(cell.tile))
                is Cell.AmbiguousCell -> print('•') // print(cell.options.size.toString())
            }
        }
        println()
    }
    println()
}

fun tileToString(tile: Tile): String {
    return when (tile) {
        is Tile.Obstruction -> "#"
        is Tile.Pipe -> when (tile.shape) {
            Shape.VERTICAL -> "┃"
            Shape.HORIZONTAL -> "━"
            Shape.TOP_RIGHT -> "┗"
            Shape.RIGHT_DOWN -> "┏"
            Shape.DOWN_LEFT -> "┓"
            Shape.LEFT_TOP -> "┛"
        }
    }
}
