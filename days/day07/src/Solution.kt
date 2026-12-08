import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition.PlatformDefault.x
import androidx.compose.ui.window.WindowPosition.PlatformDefault.y
import androidx.compose.ui.window.application
import kotlin.collections.map

// https://adventofcode.com/2026/day/7

fun part1(input: List<String>): String {
    val instructions = input.map { parseInstruction(it) }
    val lookup = instructions.groupBy { it.name }

    val shovelPosition = resolve("SHOVEL", lookup)

    return shovelPosition.toAocAnswer()
}

fun part2(input: List<String>): String {
    val statements = input.map { parseStatement(it) }
    val expandedStatements = expandStatements(statements)

    val remapping = mutableMapOf<String, String>()

    var reducedStatements = expandedStatements

    var reduced = true
    while (reduced) {
        reduced = false


        val same = reducedStatements.groupBy { it.target }.entries.filter {
            val additions = it.value.map { it.expression }.filterIsInstance<Expression.Addition>()
            val deltas = additions.map { it.left }.filterIsInstance<Expression.Constant>()
            deltas.distinct().size < deltas.size
        }

        val duplicates = same.map {
            val additions = it.value.map { it.expression }.filterIsInstance<Expression.Addition>()
            val groups = additions.groupBy {
                (it.left as Expression.Constant).value
            }
            val duplicate = groups.entries.first { it.value.size == 2 }
            duplicate.value.map { (it.right as Expression.Variable).name }
        }

        val clones = mutableListOf<Set<String>>()

        duplicates.forEach { pair ->
            val index = clones.indexOfFirst {
                pair[0] in it || pair[1] in it
            }
            if (index != -1) {
                clones[index] += pair
            } else {
                clones.add(pair.toSet())
            }
        }

        val mapping = clones.map {
            val sorted = it.toList().sortedWith { string, other ->
                val byLength = string.length.compareTo(other.length)
                if (byLength != 0) {
                    return@sortedWith byLength
                }
                string.compareTo(other)
            }
            sorted.first() to sorted.drop(1)
        }

        remapping.putAll(mapping.flatMap { (target, sources) ->
            sources.map { source -> source to target }
        }.toMap())

        val newReducedStatements = remapStatements(reducedStatements, remapping)

        if (newReducedStatements.size < reducedStatements.size) {
            reducedStatements = newReducedStatements
            reduced = true
        }

        val newClones = mutableListOf<Set<String>>()

        newReducedStatements.groupBy { it.expression }.filter {
            it.value.size > 1
        }.values.forEach { group ->
            val pair = group.map { it.target }
            val index = newClones.indexOfFirst {
                pair[0] in it || pair[1] in it
            }
            if (index != -1) {
                newClones[index] += pair
            } else {
                newClones.add(pair.toSet())
            }
        }

        val newMapping = newClones.map {
            val sorted = it.toList().sortedWith { string, other ->
                val byLength = string.length.compareTo(other.length)
                if (byLength != 0) {
                    return@sortedWith byLength
                }
                string.compareTo(other)
            }
            sorted.first() to sorted.drop(1)
        }

        remapping.putAll(newMapping.flatMap { (target, sources) ->
            sources.map { source -> source to target }
        }.toMap())

        val newNewReducedStatements = remapStatements(newReducedStatements, remapping)

        if (newNewReducedStatements.size < newReducedStatements.size) {
            reducedStatements = newNewReducedStatements
            reduced = true
        }
    }

    reducedStatements.groupBy { it.target }.values.forEach { it.printlnEach() }

    val instructions = input.map { parseInstruction(it) }
    println("Before: ${instructions.size}")
    val remappedInstructions = remapInstructions(instructions, remapping)
    println("After: ${remappedInstructions.size}")

    println(toMermaid(remappedInstructions.filter { instruction -> tried.any { it in instruction } }))

    val lookup = remappedInstructions.groupBy { it.name }

    val xPosition = resolve("X", lookup)

    return xPosition.toAocAnswer()
}

sealed interface Instruction {

    operator fun contains(name: String): Boolean = this.name == name

    val name: String

    data class Coordinate(override val name: String, val pos: Vector2) : Instruction
    data class Offset(override val name: String, val delta: Vector2, val source: String) : Instruction {
        override fun contains(name: String): Boolean {
            return this.name == name || this.source == name
        }
    }
    data class InvertedOffset(override val name: String, val delta: Vector2, val source: String) : Instruction {
        override fun contains(name: String): Boolean {
            return this.name == name || this.source == name
        }
    }
    data class Midpoint(override val name: String, val start: String, val end: String) : Instruction {
        override fun contains(name: String): Boolean {
            return this.name == name || this.start == name || this.end == name
        }
    }

    data class InvertedMidpoint(override val name: String, val midpoint: String, val endpoint: String, val resolveReversed: Boolean = false) : Instruction {
        override fun contains(name: String): Boolean {
            return this.name == name || this.midpoint == name || this.endpoint == name
        }
    }
}

fun toMermaid(instructions: List<Instruction>): String {
    val builder = StringBuilder()
    builder.append("flowchart TD\n")
    instructions.forEach { instruction ->
        when (instruction) {
            is Instruction.Coordinate -> builder.appendLine("    ${instruction.name}[${instruction.name} = ${instruction.pos.x},${instruction.pos.y}]")
            is Instruction.Offset -> builder.appendLine("    ${instruction.name} -->|${instruction.delta.x},${instruction.delta.y}| ${instruction.source}")
            is Instruction.InvertedOffset -> builder.appendLine("    ${instruction.name} -->|-(${instruction.delta.x},${instruction.delta.y})| ${instruction.source}")
            is Instruction.Midpoint -> {
                builder.appendLine("    ${instruction.name} -->|mid| ${instruction.start}")
                builder.appendLine("    ${instruction.name} -->|mid| ${instruction.end}")
            }
            is Instruction.InvertedMidpoint -> {
                builder.appendLine("    ${instruction.name} -->|imid| ${instruction.midpoint}")
                builder.appendLine("    ${instruction.name} -->|imid| ${instruction.endpoint}")
            }
        }
    }
    return builder.toString()
}

fun resolve(
    position: String,
    instructions: Map<String, List<Instruction>>,
    memoizedLocations: MutableMap<String, Vector2> = mutableMapOf(),
    alreadyVisited: Set<String> = emptySet()
): Vector2 {
    println("Resolving $position")
    if (alreadyVisited.contains(position)) {
        println("Circular dependency detected")
        throw IllegalStateException("Circular dependency detected at $position")
    }
    if (memoizedLocations.containsKey(position)) {
        println("Memoized $position")
        return memoizedLocations[position]!!
    }
    val potentialPaths = getInstructions(position, instructions)
    return potentialPaths.firstNotNullOf { (instruction, reducedInstructions) ->
        try {
            println(instruction)
            when (instruction) {
                is Instruction.Coordinate -> instruction.pos
                is Instruction.Offset -> resolve(
                    instruction.source,
                    reducedInstructions,
                    memoizedLocations,
                    alreadyVisited + position
                ) + instruction.delta
                is Instruction.InvertedOffset -> resolve(
                    instruction.source,
                    reducedInstructions,
                    memoizedLocations,
                    alreadyVisited + position
                ) + instruction.delta

                is Instruction.Midpoint -> {
                    val start = resolve(instruction.start, reducedInstructions, memoizedLocations, alreadyVisited + position)
                    val end = resolve(instruction.end, reducedInstructions, memoizedLocations, alreadyVisited + position)
                    val sum = (start + end)
                    Vector2(sum.x / 2, sum.y / 2)
                }

                is Instruction.InvertedMidpoint -> {
                    val (midpoint, endpoint) = if (instruction.resolveReversed) {
                        val endpoint = resolve(instruction.endpoint, reducedInstructions, memoizedLocations, alreadyVisited + position)
                        val midpoint = resolve(instruction.midpoint, reducedInstructions, memoizedLocations, alreadyVisited + position)
                        midpoint to endpoint
                    } else {
                        val midpoint = resolve(instruction.midpoint, reducedInstructions, memoizedLocations, alreadyVisited + position)
                        val endpoint = resolve(instruction.endpoint, reducedInstructions, memoizedLocations, alreadyVisited + position)
                        midpoint to endpoint
                    }
                    val delta = midpoint - endpoint
                    endpoint + 2 * delta
                }
            }.also {
                println("Resolved $position to $it")
                memoizedLocations[position] = it
            }
        } catch (e: Exception) {
            null
        }
    }
}

fun getInstructions(name: String, instructions: Map<String, List<Instruction>>): List<Pair<Instruction, Map<String, List<Instruction>>>> {
    val possibleInstructions = instructions[name] ?: emptyList()
    return if (possibleInstructions.isNotEmpty()) {
        possibleInstructions.flatMap { instruction ->
            val reducedInstructions = instructions.map { it.key to it.value.filter { it != instruction } }.toMap()
            if (instruction is Instruction.Midpoint) {
                listOf(
                    instruction to reducedInstructions,
//                    instruction.copy(start = instruction.end, end = instruction.start) to reducedInstructions
                )
            } else {
                listOf(
                    instruction to reducedInstructions
                )
            }
        } + findBackupInstructions(name, instructions)
    } else {
        findBackupInstructions(name, instructions)
    }
}

fun findBackupInstructions(
    name: String,
    instructions: Map<String, List<Instruction>>
): List<Pair<Instruction, Map<String, List<Instruction>>>> {
    val midpoints = instructions.values.flatten().filterIsInstance<Instruction.Midpoint>().filter {
        it.start == name || it.end == name
    }
    val midpointBackups = midpoints.flatMap { midpoint ->
        val endpoint = if (midpoint.start == name) midpoint.end else midpoint.start
        val backup = Instruction.InvertedMidpoint(name, midpoint.name, endpoint)
        val newInstructions = instructions.map { it.key to it.value.filter { it != midpoint } }.toMap().toMutableMap()
        newInstructions[name] = mutableListOf(backup)
        listOf(
            (backup as Instruction) to newInstructions,
//            (backup.copy(resolveReversed = true) as Instruction) to newInstructions,
        )
    }
    val offsets = instructions.values.flatten().filterIsInstance<Instruction.Offset>().filter { it.source == name }
    val offsetBackups = offsets.map { offset ->
        val backup = Instruction.InvertedOffset(name, -offset.delta, offset.name)
        val newInstructions = instructions.map { it.key to it.value.filter { it != offset } }.toMap().toMutableMap()
        newInstructions[name] = mutableListOf(backup)
        (backup as Instruction) to newInstructions
    }
    return midpointBackups + offsetBackups
}

fun parseInstruction(line: String): Instruction {
    return when {
        "is at" in line -> {
            val (name, pos) = line.split(" is at ")
            val (x, y) = pos.split(",").map { it.toInt() }
            Instruction.Coordinate(name, Vector2(x, y))
        }

        "from" in line -> {
            val (name, rest) = line.split(" is ")
            val (delta, source) = rest.split(" from ")
            val (dx, dy) = delta.split(",").map { it.toInt() }
            Instruction.Offset(name, Vector2(dx, dy), source)
        }

        "is between" in line -> {
            val (name, rest) = line.split(" is between ")
            val (start, end) = rest.split(" and ")
            Instruction.Midpoint(name, start, end)
        }

        else -> throw IllegalArgumentException("Unknown instruction: $line")
    }
}

fun resolveForward(instructions: List<Instruction>): Map<String, Vector2> {
    val positions = mutableMapOf<String, Vector2>()

    val remainingInstructions = instructions.toMutableList()

    var changed = true

    while (changed) {
        changed = false
        for (it in remainingInstructions.toList()) {
            when(it) {
                is Instruction.Coordinate -> {
                    positions[it.name] = it.pos
                    changed = true
                    remainingInstructions.remove(it)
                }
                is Instruction.Midpoint -> {
                    val midpoint = positions[it.name]
                    val start = positions[it.start]
                    val end = positions[it.end]
                    if (midpoint != null && start != null && end != null) {
                        changed = true
                        remainingInstructions.remove(it)
                    }
                    else if (start != null && end != null) {
                        val sum = (start + end)
                        positions[it.name] = Vector2(sum.x / 2, sum.y / 2)
                        changed = true
                        remainingInstructions.remove(it)
                    } else if (midpoint != null && start != null) {
                        positions[it.end] = 2 * midpoint + start
                        changed = true
                        remainingInstructions.remove(it)
                    } else if (midpoint != null && end != null) {
                        positions[it.start] = 2 * midpoint + end
                        changed = true
                        remainingInstructions.remove(it)
                    }
                }
                is Instruction.Offset -> {
                    val target = positions[it.name]
                    val source = positions[it.source]
                    if (source != null && target == null) {
                        positions[it.name] = source + it.delta
                        changed = true
                        remainingInstructions.remove(it)
                    } else if (source == null && target != null) {
                        positions[it.source] = target - it.delta
                        changed = true
                        remainingInstructions.remove(it)
                    } else if (source != null && target != null) {
                        changed = true
                        remainingInstructions.remove(it)
                    }
                }
                else -> {}
            }
        }
    }

    return positions
}

sealed interface Expression {
    data class Variable(val name: String): Expression {
        override fun toString(): String {
            return name
        }
    }
    data class Constant(val value: Vector2): Expression {
        override fun toString(): String {
            return value.toAocAnswer()
        }
    }
    data class Addition(val left: Expression, val right: Expression): Expression {
        override fun toString(): String {
            return "($left + $right)"
        }
    }
    data class Subtraction(val left: Expression, val right: Expression): Expression {
        override fun toString(): String {
            return "($left - $right)"
        }
    }
    data class Division(val value: Expression, val factor: Int): Expression {
        override fun toString(): String {
            return "($value / $factor)"
        }
    }
    data class Multiplication(val value: Expression, val factor: Int): Expression {
        override fun toString(): String {
            return "($value * $factor)"
        }
    }
}

data class Statement(
    val target: String,
    val expression: Expression
) {
    override fun toString(): String {
        return "$target = $expression"
    }
}

fun parseStatement(line: String): Statement {
    return when {
        "is at" in line -> {
            val (name, pos) = line.split(" is at ")
            val (x, y) = pos.split(",").map { it.toInt() }
            Statement(name, Expression.Constant(Vector2(x, y)))
        }

        "from" in line -> {
            val (name, rest) = line.split(" is ")
            val (delta, source) = rest.split(" from ")
            val (dx, dy) = delta.split(",").map { it.toInt() }
            Statement(name, Expression.Addition(Expression.Constant(Vector2(dx, dy)), Expression.Variable(source)))
        }

        "is between" in line -> {
            val (name, rest) = line.split(" is between ")
            var (start, end) = rest.split(" and ")
            if (start > end) {
                start = end.also { end = start }
            }
            Statement(name, Expression.Division(Expression.Addition(Expression.Variable(start), Expression.Variable(end)), 2))
        }

        else -> throw IllegalArgumentException("Unknown instruction: $line")
    }
}

fun expandStatements(statements: List<Statement>): List<Statement> {

    return statements.flatMap { statement ->
        when(val root = statement.expression) {
            is Expression.Addition -> {
                listOf(
                    statement,
                    Statement(
                        (root.right as Expression.Variable).name,
                        Expression.Addition(
                            Expression.Constant(-(root.left as Expression.Constant).value),
                            Expression.Variable(statement.target)
                        )
                    )
                )
            }
            is Expression.Division -> {
                val left = (root.value as Expression.Addition).left as Expression.Variable
                val right = (root.value).right as Expression.Variable
                listOf(
                    statement,
                    Statement(
                        left.name,
                        Expression.Subtraction(
                            Expression.Multiplication(Expression.Variable(statement.target), 2),
                            right
                        )
                    ),
                    Statement(
                        right.name,
                        Expression.Subtraction(
                            Expression.Multiplication(Expression.Variable(statement.target), 2),
                            left
                        )
                    )
                )
            }
            else -> {
                listOf(statement)
            }
        }
    }
}

// a = 1,3
// a = b -+ 3,6
// a = (b + c) / 2

fun buildExpression(target: String, instructions: List<Instruction>) {
    instructions.first { it.name == target }
}

fun remapInstructions(instructions: List<Instruction>, remapping: Map<String, String>): List<Instruction> {
    return instructions.map {
        when (it) {
            is Instruction.Coordinate -> it.copy(name = remap(it.name, remapping))
            is Instruction.InvertedMidpoint -> it.copy(name = remap(it.name, remapping), midpoint = remap(it.midpoint, remapping), endpoint = remap(it.endpoint, remapping))
            is Instruction.InvertedOffset -> it.copy(name = remap(it.name, remapping), source = remap(it.source, remapping))
            is Instruction.Midpoint -> it.copy(name = remap(it.name, remapping), start = remap(it.start, remapping), end = remap(it.end, remapping))
            is Instruction.Offset -> it.copy(name = remap(it.name, remapping), source = remap(it.source, remapping))
        }
    }.distinct()
}

fun remapStatements(statements: List<Statement>, remapping: Map<String, String>): List<Statement> {
    return statements.map { statement ->
        statement.copy(
            target = remap(statement.target, remapping),
            expression = remap(statement.expression, remapping)
        )
    }.distinct()
}

fun remap(name: String, remapping: Map<String, String>): String {
    val remapped = remapping[name] ?: name
    return if (remapped == name) {
        name
    } else {
        remap(remapped, remapping)
    }
}

fun remap(expression: Expression, remapping: Map<String, String>): Expression {
    return when (expression) {
        is Expression.Constant -> expression
        is Expression.Addition -> expression.copy(left=remap(expression.left, remapping), right=remap(expression.right, remapping))
        is Expression.Division -> expression.copy(value = remap(expression.value, remapping))
        is Expression.Multiplication -> expression.copy(value = remap(expression.value, remapping))
        is Expression.Subtraction -> expression.copy(left = remap(expression.left, remapping), right = remap(expression.right, remapping))
        is Expression.Variable -> expression.copy(name = remap(expression.name, remapping))
    }
}

fun main() = application {
    val positions = remember {
        val input = this::class.java.getResourceAsStream("/input.txt")!!.bufferedReader().readText().lines().filter { it.isNotBlank() }
        val instructions = input.map { parseInstruction(it) }
        resolveForward(instructions)
//         instructions.filterIsInstance<Instruction.Coordinate>()
    }
    Window(::exitApplication) {
        val minX = remember(positions) { positions.values.minOf { it.x } }
        val maxX = remember(positions) { positions.values.maxOf { it.x } }
        val minY = remember(positions) { positions.values.minOf { it.y } }
        val maxY = remember(positions) { positions.values.maxOf { it.y } }
        val width = maxX - minX
        val height = maxY - minY
        val normalized = remember(positions) {
            positions.values.map { Offset((it.x.toFloat() - minX) / width, (it.y.toFloat() - minY) / height) }
        }
        Canvas(Modifier.fillMaxSize()) {
            val scale = minOf(size.width, size.height)
            normalized.forEach {
                drawCircle(Color.Black, radius = 10f, center = it * scale)
            }
        }
    }
}

val tried = listOf(
    "X",
    "FS",
    "VWGP",
    "FJHP",
    "NTQS",
    "DBKRBP",
    "KSKNTD",
    "BNWKBP",
    "HK",
    "JF",
    "NMHTTW",
    "FMPB",
    "FSGSM",
    "GCT",
    "FTHMW",
    "RNW",
    "QS",
    "KBR",
    "PTGVB",
    "VSJT",
    "MR",
    "TFHPV",
    "MR",
    "TJR",
    "WQPVMC",
    "MR",
    "QHGRN",
    "MR",
    "RBHJNK",
    "QJR",
    "DM",
    "MG",
    "DSVPQ",
    "NVW",
    "CRFHJ",
    "VMPBW",
    "CRFHJ",
    "RF",
    "CRFHJ",
    "BVWRWH",
    "JN",
    "MCSGNC",
    "TS",
    "KNBHS",
    "NTRQN",
    "GF",
    "PG",
    "GF",
    "GBKMC",
    "GF",
    "CMGSJ",
    "PCM",
    "WGJDR",
    "SD",
    "NKBQ",
    "WMCRMW",
    "CDHJ",
    "SGT",
    "HW",
    "CDHJ",
    "HW",
    "QGSD",
    "VSTST",
    "HNQDGS",
    "BRS",
    "GPJN",
    "RMKTT",
    "VCN",
    "MFTJ",
    "SGFJVC",
    "MND",
    "VCN",
    "CPVK",
    "VCN",
    "VJC",
    "TP",
    "CG",
    "HNPRDK",
    "HR",
    "TSDSD",
    "QP",
    "TSDSD",
    "VB",
    "TSDSD",
    "SGBMH",
    "MMVF",
    "FGFFMM",
    "WKV",
    "FK",
    "SHJS",
    "MPHTH",
    "HTC",
    "HGSM",
    "VJKM",
    "FFWFJR",
    "NHGRSC",
    "QKDFT",
    "BDF",
    "KC",
    "KKWVRD",
    "BS",
    "DTHT",
    "JTQJJ",
    "FGH",
    "JSP",
    "MSHKF",
    "MFG",
    "VS",
).distinct()