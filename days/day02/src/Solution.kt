// https://adventofcode.com/2026/day/2

val colorSequence = "roygbv"

val moveLookup = colorSequence.flatMap { from ->
    colorSequence.map { to ->
        val step = if (from == to) {
            colorSequence.length
        } else {
            val distance = colorSequence.indexOf(to) - colorSequence.indexOf(from)
            if (distance < 0) {
                distance + colorSequence.length
            } else {
                distance
            }
        }
        (from to to) to step
    }
}.toMap()

fun part1(input: List<String>): Int {
    val program = input.first()
    var pos = 'r'
    var distance = 0
    program.forEach { to ->
        val step = moveLookup[pos to to] ?: throw IllegalArgumentException("Invalid move: $pos to $to")
        pos = to
        distance += step
    }
    return distance
}

fun part2(input: List<String>): Int {
    val program = input.first()
    val grouped = program.groupBy { it }
    val counts = grouped.mapValues { it.value.size }.toMutableMap()
    var current = 'r'
    var distance = 0

    while (counts.isNotEmpty()) {
        val nextBestMove = counts.keys.maxBy { moveLookup[current to it]!! }
        val count = counts[nextBestMove] ?: 0
        if (current != nextBestMove) {
            if (count > 0) {
                distance += moveLookup[current to nextBestMove]!! + (count - 1) * 6
            }
        } else {
            distance += count * 6
        }
        current = nextBestMove
        counts.remove(nextBestMove)
    }

    return distance
}

