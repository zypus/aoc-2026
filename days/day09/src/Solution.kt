import kotlin.collections.forEachIndexed

// https://adventofcode.com/2026/day/9

fun part1(input: List<String>): Long {
    val grid = parseInput(input)
    printGrid(grid)
    val solved = collapseGrid(grid)
    printGrid(solved)
    return printTime(solved)
}

fun part2(input: List<String>): Long {
    val grid = parseInput(input)
    printGrid(grid)
    val collapsed = fullyCollapse(grid)
    printGrid(collapsed)

    return printTime(collapsed)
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
                    val possible = directions.all { dir ->
                        grid.getOrNull(pos + dir)?.directions?.contains(-dir) ?: false
                    }
                    val allowed = listOf(Vector2.UP, Vector2.RIGHT, Vector2.DOWN, Vector2.LEFT)
                        .filter { it !in directions }
                        .all {
                            val cell = grid.getOrNull(pos + it) as? Cell.CollapsedCell ?: return@all true
                            !cell.directions.contains(-it)
                        }
                    possible && allowed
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

fun fullyCollapse(grid: Grid<Cell>): Grid<Cell> {
    var done = false
    var newGrid = grid
    while (!done) {
        val collapsedGrid = collapseGrid(newGrid)
        val removedGrid = removeImpossibleOptions(collapsedGrid)
        done = printTime(newGrid) == printTime(removedGrid) || removedGrid.none { it is Cell.AmbiguousCell }
        newGrid = removedGrid
    }
    return newGrid
}

fun removeImpossibleOptions(grid: Grid<Cell>): Grid<Cell> {
    val endpointPairs = findNeighbouringEnds(grid)
    val impossibleDirections = mutableMapOf<Vector2, MutableSet<Vector2>>()
    val maxTrace = grid.cells.count { it !is Cell.CollapsedCell || it.tile != Tile.Obstruction } + 1
    loop@ for ((left, right) in endpointPairs) {
        val proposedGrid = Grid(grid.cellsWithPositions.map { (pos, cell) ->
            if (left.pos == pos) {
                val dir = right.pos - left.pos
                val ambiguousCell = (cell as Cell.AmbiguousCell)
                val option = ambiguousCell.options.firstOrNull() { it.directions.contains(dir) && it.directions.contains(left.dir) } ?: continue@loop
                Cell.CollapsedCell(option)
            } else if (right.pos == pos) {
                val dir = left.pos - right.pos
                val ambiguousCell = (cell as Cell.AmbiguousCell)
                val option = ambiguousCell.options.firstOrNull() { it.directions.contains(dir) && it.directions.contains(right.dir) } ?: continue@loop
                Cell.CollapsedCell(option)
            } else {
                cell
            }
        }, grid.width)
        val trace = trace(left.pos, proposedGrid)
        if (trace.isClosed && trace.path.size != maxTrace) {
            impossibleDirections.getOrPut(left.pos) { mutableSetOf() }.add(right.pos - left.pos)
            impossibleDirections.getOrPut(right.pos) { mutableSetOf() }.add(left.pos - right.pos)
        }
    }

    return Grid(grid.cellsWithPositions.map { (pos, cell) ->
        if (impossibleDirections.containsKey(pos)) {
            val dirs = impossibleDirections[pos]!!
            val ambiguousCell = (cell as Cell.AmbiguousCell)
            val reducedOptions = ambiguousCell.options.filterNot { it.directions.any { d -> d in dirs} }
            if (reducedOptions.size == 1) {
                Cell.CollapsedCell(reducedOptions.first())
            } else {
                cell.copy(options = reducedOptions)
            }
        } else {
            cell
        }
    }, grid.width)
}

data class Endpoint(val pos: Vector2, val dir: Vector2)

fun findNeighbouringEnds(grid: Grid<Cell>): List<Pair<Endpoint, Endpoint>> {
    return grid.cellsWithPositions
        .filter{ (_, cell) -> cell is Cell.AmbiguousCell }
        .flatMap { (pos, _) ->
            if (isEndpoint(pos, grid)) {
                listOf(Vector2.RIGHT, Vector2.DOWN).filter { dir ->
                    isEndpoint(pos + dir, grid)
                }.map { dir ->
                    Endpoint(pos, getEnds(pos, grid).first()) to Endpoint(pos + dir, getEnds(pos + dir, grid).first())
                }
            } else {
                emptyList()
            }
        }
}

fun isEndpoint(pos: Vector2, grid: Grid<Cell>): Boolean {
    val cell = grid.getOrNull(pos) as? Cell.AmbiguousCell ?: return false
    return cell.options.any { option ->
        option.directions.any { dir ->
            grid[pos + dir] is Cell.CollapsedCell
        }
    }
}

fun getEnds(pos: Vector2, grid: Grid<Cell>): Set<Vector2> {
    val cell = grid[pos] as? Cell.AmbiguousCell ?: return emptySet()
    return cell.options.flatMap { option ->
        option.directions.mapNotNull { dir ->
            if(grid[pos + dir] is Cell.CollapsedCell) {
                dir
            } else {
                null
            }
        }
    }.toSet()
}

data class Trace(val path: List<Vector2>) {
    val isClosed: Boolean = path.isNotEmpty() && path.first() == path.last()
}

fun trace(start: Vector2, grid: Grid<Cell>): Trace {
    val startCell = grid[start] as? Cell.CollapsedCell ?: return Trace(emptyList())
    val path = startCell.tile.directions.fold(emptySet<Vector2>()) { agg, startDir ->
        var currentDir = startDir
        val path = mutableListOf(start)
        var current = start + currentDir
        while (current != start) {
            when (val cell = grid[current]) {
                is Cell.CollapsedCell -> {
                    path.add(current)
                    currentDir = cell.tile.directions.first { it != -currentDir }
                    current += currentDir
                }
                else -> return@fold agg + path.toSet()
            }
        }
        return Trace(path + current)
    }

    return Trace(path.toList())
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

fun printGrid(grid: Grid<Cell>, highlight: Set<Vector2> = emptySet(), showOptions: Boolean = false) {
    grid.forEachRowIndexed { y, row ->
        row.forEachIndexed { x, cell ->
            val rep = when (cell) {
                is Cell.CollapsedCell -> tileToString(cell.tile)
                is Cell.AmbiguousCell -> if (showOptions) cell.options.size.toString() else "•"
            }
            if (highlight.contains(Vector2(x, y))) print(rep.red())
            else print(rep)
        }
        println()
    }
    println()
}

fun printGridOptions(grid: Grid<Cell>) {
    val gridString = List(grid.height * 3) {
        MutableList(grid.width * 3) { ' ' }
    }
    grid.forEachRowIndexed { y, row ->
        row.forEachIndexed { x, cell ->
            val rep = when (cell) {
                is Cell.CollapsedCell -> tileToBigString(cell.tile).lines().forEachIndexed { i, line ->
                    gridString[y * 3 + i][x * 3] = line[0]
                    gridString[y * 3 + i][x * 3 + 1] = line[1]
                    gridString[y * 3 + i][x * 3 + 2] = line[2]
                }
                is Cell.AmbiguousCell -> cell.options.forEachIndexed { index, pipe ->
                    val xx = index % 3
                    val yy = index / 3
                    gridString[y * 3 + yy][x * 3 + xx] = tileToString(pipe)[0]
                }
            }
        }
    }
    gridString.forEach { line ->
        println(line.joinToString(""))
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

fun tileToBigString(tile: Tile): String {
    return when (tile) {
        is Tile.Obstruction -> """
            OOO
            OOO
            OOO
        """.trimIndent()
        is Tile.Pipe -> when (tile.shape) {
            Shape.VERTICAL -> " # \n # \n # "
            Shape.HORIZONTAL -> "   \n###\n   "
            Shape.TOP_RIGHT -> " # \n ##\n   "
            Shape.RIGHT_DOWN -> "   \n ##\n # "
            Shape.DOWN_LEFT -> "   \n## \n # "
            Shape.LEFT_TOP -> " # \n## \n   "
        }
    }
}
