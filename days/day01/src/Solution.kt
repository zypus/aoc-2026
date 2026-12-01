// https://adventofcode.com/2026/day/1

fun part1(input: List<String>): Int? {
    return input.asSequence().map { it.toInt() }
        .groupBy { it }
        .toList()
        .sortedByDescending { it.second.size }
        .map { it.first }
        .take(3)
        .fold(1) { acc, it -> acc * it }
}

fun part2(input: List<String>): Int? {
    return input.asSequence().map { it.toInt() }
        .groupBy { it }
        .toList()
        .sortedBy { it.second.size }
        .map { it.first }
        .take(3)
        .fold(1) { acc, it -> acc * it }
}

