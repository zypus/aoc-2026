// https://adventofcode.com/2026/day/8

fun part1(input: List<String>): String {
    val situation = parseInput(input)

    val minLength = situation.passwordStart - 1 + situation.passwordLength

    val hashed = hash(situation.seed, 1, minLength)

    val password = hashed.substring(situation.passwordStart - 1, situation.passwordStart - 1 + situation.passwordLength)

    return password
}

fun part2(input: List<String>): Int? {
    return null
}

fun hash(input: String, n: Int, minLength: Int): String {
    if (input.length >= minLength) {
        return input
    }

    val extension = input.substring(n-1,n-1 + n).reversed()

    return hash(input + extension, n + 1, minLength)
}

data class Input(
    val seed: String,
    val passwordStart: Int,
    val passwordLength: Int
)

fun parseInput(input: List<String>): Input {
    val seed = input.first().split(": ").last()
    val passwordStart = input[1].split(": ").last().toInt()
    val passwordLength = input[2].split(": ").last().toInt()
    return Input(seed, passwordStart, passwordLength)
}
