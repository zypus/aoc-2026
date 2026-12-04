import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

// https://adventofcode.com/2026/day/4

fun part1(input: List<String>): Int? {
    return input.sumOf { barcode ->
        val alphabet = barcode.filter { it != '?' }.toCharArray().toSet()
        if (alphabet.size <= 1) return@sumOf 1
        val sequence = findSequence(barcode.replace("?", ".").toRegex(), alphabet)
        sequence?.length ?: 0
    }
}

fun part2(input: List<String>): Int? {
    val barcode = input.joinToString("")

    val alphabet = barcode.filter { it != '?' }.toCharArray().toSet()

    if (alphabet.size <= 1) return 1

    var instruction = 2

    while (true) {
        val sequence = runCatching {
            barcode.windowedSequence(instruction, step = instruction, partialWindows = true).reduce { pattern, string ->
                pattern.zip(string.padEnd(pattern.length, '?')).map { (p, c) ->
                    when (p) {
                        '?' -> c
                        c -> c
                        else -> {
                            if (c == '?') {
                                p
                            } else {
                                throw IllegalArgumentException("Pattern does not match")
                            }
                        }
                    }
                }.joinToString("")
            }
        }
        if (sequence.isSuccess) {
            return sequence.getOrNull()?.length ?: 0
        }
        instruction++
        if (instruction > barcode.length) {
            throw IllegalArgumentException("Something not right")
        }
    }

}

tailrec fun findSequence(barcode: Regex, alphabet: Set<Char>, prefixes: List<String> = listOf("")): String? {
    if (prefixes.isNotEmpty() && prefixes.first().length >= barcode.pattern.length) {
        return null
    }
    val newPrefixes = prefixes.flatMap { prefix ->
        alphabet.map { char ->
            val sequence = prefix + char
            val newBarcode = printer(sequence, barcode.pattern.length)
            if (newBarcode.matches(barcode)) {
                return sequence
            }
            sequence
        }
    }
    return findSequence(barcode, alphabet, newPrefixes)
}

fun printer(sequence: String, length: Int): String {
    return sequence.repeat(length / sequence.length + 1).take(length)
}

