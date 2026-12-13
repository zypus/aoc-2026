// https://adventofcode.com/2026/day/10

fun part1(input: List<String>): Long {

    val regions = input
        .split { it.isEmpty() }
        .map { lines ->
            parseRegion(lines)
        }

    val regionScores = regions.map { region ->
        val robots = region.cellsWithPositions.filter { it.second == Tile.ROBOT }
        robots.sumOf { (pos, _) ->
            val path = aStar(
                start = pos,
                isGoal = { region.getOrNull(it) == Tile.SHELTER },
                cost = { _, _ -> 1 },
                neighbourhood = { pos ->
                    region.getNeighborPositions(pos) {
                        it != Tile.CRYSTAL
                    }
                },
                heuristic = {
                    1
                }
            )
            if (path != null) {
                printRegion(region, path.toSet())
            }
            val length = path?.size ?: return@sumOf 0
            (length - 1).toLong()
        }
    }

    return regionScores.reduce { acc, i -> acc * i }
}

fun part2(input: List<String>): Int? {
    return null
}

enum class Tile {
    PATH,
    CRYSTAL,
    ROBOT,
    SHELTER
}

fun parseRegion(lines: List<String>): Grid<Tile> {
    return Grid(lines.map { line ->
        line.map { char ->
            when (char) {
                '.' -> Tile.PATH
                '#' -> Tile.CRYSTAL
                '@' -> Tile.ROBOT
                'S' -> Tile.SHELTER
                else -> error("Invalid tile: $char")
            }
        }
    })
}

fun printRegion(region: Grid<Tile>, path: Set<Vector2> = emptySet()) {
    region.forEachRowIndexed { y, row ->
        row.forEachIndexed { x, tile ->
            val rep = when(tile) {
                Tile.PATH -> "."
                Tile.CRYSTAL -> "#"
                Tile.ROBOT -> "@"
                Tile.SHELTER -> "S"
            }
            if (path.contains(Vector2(x, y))) {
                print(rep.red())
            } else {
                print(rep)
            }
        }
        println()
    }
    println()
}

