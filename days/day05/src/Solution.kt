// https://adventofcode.com/2026/day/5

fun part1(input: List<String>): Int? {
    val buttons = input.first().split(" ").map { parseButton(it) } + Button.NOOP

    val possibleResults = buttons.flatMap { firstButton ->
        val result = firstButton.run(0)
        buttons.flatMap { secondButton ->
            val secondResult = secondButton.run(result)
            buttons.map { thirdButton ->
                thirdButton.run(secondResult)
            }
        }
    }.distinct()

    return possibleResults.sum()
}

fun part2(input: List<String>): Int? {
    val buttons = input.first().split(" ").map { parseButton(it) }

    val reachableNumbers = mutableSetOf<Int>()
    val openSet = buttons.map { 0 to it }.toMutableSet()

    while (openSet.isNotEmpty()) {
        val valueAndButton = openSet.first()
        openSet.remove(valueAndButton)
        val (value, button) = valueAndButton
        val newValue = button.run(value)
        if (newValue < 10000) {
            if (newValue !in reachableNumbers) {
                reachableNumbers.add(newValue)
                openSet.addAll(buttons.map { newValue to it })
            }
        }
    }

    return reachableNumbers.sum()
}

sealed interface Button {

    fun run(input: Int): Int

    data class Constant(val value: Int) : Button {
        override fun run(input: Int): Int {
            if (input == 0) return value
            return input * 10 + value
        }
    }

    data class Times(val value: Int): Button {
        override fun run(input: Int): Int {
            return input * value
        }
    }

    data class Divided(val value: Int): Button {
        override fun run(input: Int): Int {
            return input / value
        }
    }

    data class Replace(val value: Int, val by: Int): Button {
        override fun run(input: Int): Int {
            return input.toString().replace(value.toString(), by.toString()).toInt()
        }
    }

    data object Octal: Button {
        override fun run(input: Int): Int {
            return input.toString(8).toInt()
        }
    }

    data object Backspace: Button {
        override fun run(input: Int): Int {
            return input / 10
        }
    }

    data object NOOP: Button {
        override fun run(input: Int): Int {
            return input
        }
    }

}

fun parseButton(button: String): Button {
    val trimmed = button.trim('[', ']')
    return when {
        trimmed.startsWith("*") -> Button.Times(trimmed.drop(1).toInt())
        trimmed.startsWith("/") -> Button.Divided(trimmed.drop(1).toInt())
        trimmed.contains("->") -> {
            val (a, b) = trimmed.split("->").map { it.toInt() }
            Button.Replace(a,b)
        }
        trimmed == "oct" -> Button.Octal
        trimmed == "bksp" -> Button.Backspace
        trimmed.toIntOrNull() != null -> Button.Constant(trimmed.toInt())
        else -> error("Unknown button: $button")
    }
}