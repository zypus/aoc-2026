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
//                printRegion(region, path.toSet())
            }
            val length = path?.size ?: return@sumOf 0
            (length - 1).toLong()
        }
    }

    return regionScores.reduce { acc, i -> acc * i }
}

fun part2(input: List<String>): Long {
    val regions = input
        .split { it.isEmpty() }
        .map { lines ->
            parseRegion(lines)
        }

//    playMoves(regions.last(), "RRRLDLLDDDDRRDDRRRRUULLLUURRRRDDDD")

    val regionScores = regions.map { region ->
        val robots = region.cellsWithPositions.filter { it.second == Tile.ROBOT }
        val currentPositions = robots.map { it.first }
        val remainingMoves = robots.map { (pos, _) ->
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
                    0
                }
            )
            path!!.windowed(2, 1, partialWindows = false).map { (a, b) ->
                b - a
            }
        }

        val path = aStar(
            currentPositions to remainingMoves,
            isGoal = { (positions, _) ->
                positions.all { region.getOrNull(it) == Tile.SHELTER }
            },
            cost = { _, _ -> 1 },
            neighbourhood = { (positions, remainingMoves) ->
                val moves = listOf(Vector2.LEFT, Vector2.RIGHT, Vector2.UP, Vector2.DOWN)
                    .filter { move ->
                        positions.any { pos -> region.getOrNull(pos + move) != Tile.CRYSTAL }
                    }
                moves.map { move ->
                    val newPositionsAndMoves = positions.zip(remainingMoves).map { (pos, remaining) ->
                        val passable = region.getOrNull(pos + move) != Tile.CRYSTAL
                        if (passable) {
                            if (remaining.firstOrNull() == move) {
                                (pos + move) to remaining.drop(1)
                            } else {
                                (pos + move) to (listOf(-move) + remaining)
                            }
                        } else {
                            pos to remaining
                        }
                    }
                    newPositionsAndMoves.map { it.first } to newPositionsAndMoves.map { it.second }
                }
            },
            heuristic = { (_, remainingMoves) ->
                remainingMoves.maxOf { it.size }
            }
        )

        val actions = path!!.windowed(2, 1, partialWindows = false).map { (before, after) ->
            before.second.zip(after.second).firstNotNullOf { (a, b) ->
                if (b.size < a.size) {
                    a.first()
                } else if (b.size > a.size) {
                    -b.first()
                } else {
                    null
                }
            }
        }

        println(actions.joinToString("") { it.toLetter() })

//        path!!.forEach { (currentPositions, remainingMoves) ->
//            val updatedRegion = Grid(region.cellsWithPositions.map {
//                if (it.first in currentPositions) {
//                    Tile.ROBOT
//                } else {
//                    region[it.first].takeUnless { it == Tile.ROBOT } ?: Tile.PATH
//                }
//            }, region.width)
//            printRegion(updatedRegion)
//        }

        actions.size.toLong().also { println(it) }
    }

    return regionScores.reduce { acc, i -> acc * i }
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
                Tile.PATH -> " "
                Tile.CRYSTAL -> "█"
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

fun Vector2.toMove() = when {
    this == Vector2.ZERO -> "none"
    this == Vector2.LEFT -> "left"
    this == Vector2.UP -> "up"
    this == Vector2.RIGHT -> "right"
    this == Vector2.DOWN -> "down"
    else -> this.toString()
}

fun Vector2.toLetter() = when {
    this == Vector2.ZERO -> " "
    this == Vector2.LEFT -> "L"
    this == Vector2.UP -> "U"
    this == Vector2.RIGHT -> "R"
    this == Vector2.DOWN -> "D"
    else -> this.toString()
}

fun playMoves(region: Grid<Tile>, moves: String) {
    val positions = region.cellsWithPositions.filter { it.second == Tile.ROBOT }.map { it.first }
    val mapped = moves.scan(positions) { pos, m ->
        val move = when(m) {
            'L' -> Vector2.LEFT
            'U' -> Vector2.UP
            'R' -> Vector2.RIGHT
            'D' -> Vector2.DOWN
            else -> Vector2.ZERO
        }
        val nextPositions = pos.map { p ->
            if (region.getOrNull(p + move) != Tile.CRYSTAL) {
                p + move
            } else {
                p
            }
        }
        nextPositions
    }
    mapped.forEach { positions ->
        val updatedRegion = Grid(region.cellsWithPositions.map {
            if (it.first in positions) {
                Tile.ROBOT
            } else {
                region[it.first].takeUnless { it == Tile.ROBOT } ?: Tile.PATH
            }
        }, region.width)
        printRegion(updatedRegion)
    }
}