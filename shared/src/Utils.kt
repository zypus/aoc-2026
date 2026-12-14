import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import java.lang.Integer.min
import java.math.BigInteger
import java.security.MessageDigest
import java.util.PriorityQueue
import kotlin.collections.map
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Helpful stuff from previous aocs
 */

/**
 * Converts string to md5 hash.
 */
fun String.md5(): String = BigInteger(1, MessageDigest.getInstance("MD5").digest(toByteArray())).toString(16)

fun <E> Collection<E>.split(limit: Int = -1, condition: (E) -> Boolean): List<List<E>> {
    val splits = mutableListOf<List<E>>()
    var currentSplit = mutableListOf<E>()
    for (element in this) {
        if (condition(element) && (limit == -1 || splits.size - 1 < limit)) {
            splits.add(currentSplit)
            currentSplit = mutableListOf()
        } else {
            currentSplit.add(element)
        }
    }
    if (currentSplit.isNotEmpty()) {
        splits.add(currentSplit)
    }
    return splits
}

data class Vector2(val x: Int = 0, val y: Int = 0) {
    override fun toString(): String {
        return "($x,$y)"
    }

    companion object {
        val ZERO = Vector2(0, 0)
        val LEFT = Vector2(-1, 0)
        val RIGHT = Vector2(1, 0)
        val UP = Vector2(0, -1)
        val DOWN = Vector2(0, 1)
    }

    val manhattanLength: Int get() = abs(x) + abs(y)
}

operator fun Vector2.plus(other: Vector2) = Vector2(x + other.x, y + other.y)
operator fun Vector2.minus(other: Vector2) = Vector2(x - other.x, y - other.y)
operator fun Vector2.unaryMinus(): Vector2 = Vector2(-x, -y)

operator fun Vector2.times(factor: Int) = Vector2(x * factor, y * factor)

operator fun Int.times(vector: Vector2) = Vector2(vector.x * this, vector.y * this)

fun Vector2.manhattanDistanceTo(other: Vector2) = abs(x - other.x) + abs(y - other.y)


fun Vector2.toVector2D(): Vector2D = Vector2D(x.toDouble(), y.toDouble())

fun Vector2.toAocAnswer(): String = "$x,$y"

data class Vector2L(val x: Long = 0L, val y: Long = 0L) {

    constructor(x: Number, y: Number) : this(x.toLong(), y.toLong())

    override fun toString(): String {
        return "($x,$y)"
    }

    companion object {
        val ZERO = Vector2L(0, 0)
        val LEFT = Vector2L(-1, 0)
        val RIGHT = Vector2L(1, 0)
        val UP = Vector2L(0, -1)
        val DOWN = Vector2L(0, 1)
    }
}

operator fun Vector2L.plus(other: Vector2L) = Vector2L(x + other.x, y + other.y)
operator fun Vector2L.minus(other: Vector2L) = Vector2L(x - other.x, y - other.y)
operator fun Vector2L.unaryMinus(): Vector2L = Vector2L(-x, -y)

operator fun Vector2L.times(factor: Int) = Vector2L(x * factor, y * factor)

operator fun Int.times(vector: Vector2L) = Vector2L(vector.x * this, vector.y * this)

fun Vector2L.manhattanDistanceTo(other: Vector2L) = abs(x - other.x) + abs(y - other.y)

data class Vector2D(val x: Double = 0.0, val y: Double = 0.0) {
    override fun toString(): String {
        return "($x,$y)"
    }

    companion object {
        val ZERO = Vector2D(0.0, 0.0)
        val LEFT = Vector2D(-1.0, 0.0)
        val RIGHT = Vector2D(1.0, 0.0)
        val UP = Vector2D(0.0, -1.0)
        val DOWN = Vector2D(0.0, 1.0)
    }
}

operator fun Vector2D.minus(other: Vector2D) = Vector2D(x - other.x, y - other.y)
operator fun Vector2D.plus(other: Vector2D) = Vector2D(x + other.x, y + other.y)
operator fun Vector2D.times(factor: Double) = Vector2D(x *factor, y * factor)
operator fun Vector2D.div(divisor: Double) = Vector2D(x / divisor, y / divisor)

operator fun Number.times(vector: Vector2D) = Vector2D(this.toDouble() * vector.x, this.toDouble() * vector.y)

fun Vector2D.length() = sqrt(x * x + y * y)
fun Vector2D.normalized() = Vector2D(x / length(), y / length())

data class Vector3(val x: Int = 0, val y: Int = 0, val z: Int = 0) {
    override fun toString(): String {
        return "($x,$y,$z)"
    }

    val elements: List<Int> get() = listOf(x, y, z)
}

operator fun Vector3.plus(other: Vector3) = Vector3(x + other.x, y + other.y, z + other.z)
operator fun Vector3.minus(other: Vector3) = Vector3(x - other.x, y - other.y, z - other.z)

operator fun Vector3.unaryMinus() = Vector3(-x, -y, -z)

fun Vector3.cross(other: Vector3): Vector3 {
    return Vector3(
        y * other.z - other.y * z,
        other.x * z - x * other.z,
        x * other.y - other.x * y
    )
}

fun Int.squared(): Long = this.toLong() * this.toLong()

fun Vector3.squaredLength(): Long = x.squared() + y.squared() + z.squared()

data class Vector3D(val x: Double = 0.0, val y: Double = 0.0, val z: Double = 0.0)  {
    override fun toString(): String {
        return "($x,$y,$z)"
    }
}

val Vector3D.xy: Vector2D get() = Vector2D(x, y)

operator fun Vector3D.plus(other: Vector3D) = Vector3D(x + other.x, y + other.y, z + other.z)
operator fun Vector3D.minus(other: Vector3D) = Vector3D(x - other.x, y - other.y, z - other.z)
operator fun Vector3D.unaryMinus(): Vector3D = Vector3D(-x, -y, -z)

operator fun Vector3D.times(factor: Double) = Vector3D(x * factor, y * factor, z * factor)
operator fun Vector3D.div(divider: Double) = Vector3D(x / divider, y / divider, z / divider)

fun Vector3D.toVector3L(): Vector3L = Vector3L(x.toLong(), y.toLong(), z.toLong())

fun Vector3D.length() = sqrt(x * x + y * y + z * z)

fun Vector3D.normalized() = Vector3D(x / length(), y / length(), z / length())

fun Vector3D.dot(other: Vector3D) = x * other.x + y * other.y + z * other.z

fun Vector3D.cross(other: Vector3D): Vector3D {
    return Vector3D(
        y * other.z - other.y * z,
        other.x * z - x * other.z,
        x * other.y - other.x * y
    )
}

data class Vector3L(val x: Long = 0, val y: Long = 0, val z: Long = 0) {
    override fun toString(): String {
        return "($x,$y,$z)"
    }
}

operator fun Vector3L.plus(other: Vector3L) = Vector3L(x + other.x, y + other.y, z + other.z)
operator fun Vector3L.minus(other: Vector3L) = Vector3L(x - other.x, y - other.y, z - other.z)
operator fun Vector3L.unaryMinus(): Vector3L = Vector3L(-x, -y, -z)

operator fun Vector3L.times(factor: Long) = Vector3L(x * factor, y * factor, z * factor)
operator fun Vector3L.div(divider: Long) = Vector3L(x / divider, y / divider, z / divider)

fun Vector3L.toVector3D(): Vector3D = Vector3D(x.toDouble(), y.toDouble(), z.toDouble())

fun <T> List<T>.permutations(): List<List<T>> {
    return if (size == 1) {
        listOf(this)
    } else {
        flatMapIndexed { index, it ->
            val subList = this.slice(indices.toList().filter { i -> i != index })
            subList.permutations().map { perm ->
                listOf(it) + perm
            }
        }
    }
}

fun List<String>.transpose(): List<String> {
    val transposed = MutableList(first().length) { "" }
    forEach { line ->
        line.forEachIndexed { index, c ->
            transposed[index] = transposed[index] + c
        }
    }
    return transposed
}
/**
 * The cleaner shorthand for printing output.
 */
fun <T: Any?> T.print(): T {
    println(this)
    return this
}

fun <E> Collection<E>.printlnEach(): Collection<E> = this.onEach { println(it) }

enum class GridBoundaryCondition {
    EDGE,
    WRAP
}

fun posMod(x: Int, y: Int): Int {
    val m = x % y;
    return if (m < 0) m + y else m
}

class Grid<T>(cells2D: List<List<T>>, val boundaryCondition: GridBoundaryCondition = GridBoundaryCondition.EDGE): Collection<T> {

    constructor(cells: List<T>, width: Int, boundaryCondition: GridBoundaryCondition = GridBoundaryCondition.EDGE): this(cells.windowed(width, width), boundaryCondition)

    val width: Int = cells2D.getOrNull(0)?.size ?: 0
    val height: Int = cells2D.size

    val cells: List<T> = cells2D.flatten()
    operator fun get(x: Int, y: Int): T = when(boundaryCondition) {
        GridBoundaryCondition.EDGE -> cells[y * width + x]
        GridBoundaryCondition.WRAP -> cells[posMod(y, height) * width + posMod(x, width)]
    }

    val cellsWithPositions: List<Pair<Vector2, T>> get() = cells.mapIndexed { index, cell -> Vector2(index % width, index / width) to cell }

    val rows: List<List<T>> get() = cells.windowed(width, width)

    fun isInBounds(x: Int, y: Int): Boolean = x in 0..<width && y in 0..<height
    fun isInBounds(pos: Vector2): Boolean = isInBounds(pos.x, pos.y)

    fun getOrNull(x: Int, y: Int): T? = if (boundaryCondition == GridBoundaryCondition.WRAP || isInBounds(x, y)) {
        get(x, y)
    } else {
        null
    }

    fun getNeighbors(pos: Vector2, isValid: (T) -> Boolean = { true }): List<T> {
        return FOURWAY_DIRECTIONS.mapNotNull {
            getOrNull(pos.x + it.x, pos.y + it.y)
        }.filter(isValid)
    }

    fun getNeighborPositions(pos: Vector2, isValid: (T) -> Boolean = { true }): List<Vector2> {
        return FOURWAY_DIRECTIONS.filter {
            val cell = getOrNull(pos.x + it.x, pos.y + it.y) ?: return@filter false
            isValid(cell)
        }.map { pos + it }
    }

    operator fun get(position: Vector2): T = get(position.x, position.y)
    fun getOrNull(position: Vector2): T? = getOrNull(position.x, position.y)

    fun forEachRow(block: (row: List<T>) -> Unit) = cells.windowed(width, width).forEach(block)
    fun forEachRowIndexed(block: (index: Int, row: List<T>) -> Unit) = cells.windowed(width, width).forEachIndexed(block)
    fun <R> mapRows(block: (row: List<T>) -> R) = cells.windowed(width, width).map(block)
    fun <R> mapRowsIndexed(block: (index: Int, row: List<T>) -> R) = cells.windowed(width, width).mapIndexed(block)

    fun <R> mapEachCell(block: (pos: Vector2, cell: T) -> R) = cells.mapIndexed { index, cell ->
        val pos = indexToPos(index)
        block(pos, cell)
    }

    fun indexToPos(index: Int): Vector2 {
        return Vector2(index % width, index / width)
    }

    override val size: Int = width * height

    override fun isEmpty(): Boolean {
        return cells.isEmpty()
    }

    override fun iterator(): Iterator<T> {
        return cells.iterator()
    }

    override fun containsAll(elements: Collection<T>): Boolean {
        return cells.containsAll(elements)
    }

    override fun contains(element: T): Boolean {
        return cells.contains(element)
    }

}

fun <L> reconstructPath(cameFrom: Map<L, L>, end: L): List<L> {
    val path = mutableListOf(end)
    var current = end
    while (current in cameFrom) {
        current = cameFrom[current]!!
        path.add(0, current)
    }
    return path
}

val FOURWAY_DIRECTIONS = listOf(
    Vector2.LEFT,
    Vector2.RIGHT,
    Vector2.UP,
    Vector2.DOWN
)
val EIGHTWAY_DIRECTIONS = listOf(
    Vector2.LEFT,
    Vector2.RIGHT,
    Vector2.UP,
    Vector2.DOWN,
    Vector2.LEFT + Vector2.UP,
    Vector2.LEFT + Vector2.DOWN,
    Vector2.RIGHT + Vector2.UP,
    Vector2.RIGHT + Vector2.DOWN
)

fun fourWayNeighbourhood(pos: Vector2): List<Vector2> {
    return FOURWAY_DIRECTIONS.map { pos + it }
}

fun eightWayNeighbourhood(pos: Vector2): List<Vector2> {
    return EIGHTWAY_DIRECTIONS.map { pos + it }
}

fun <L: Any> aStar(
    start: L,
    isGoal: (L) -> Boolean,
    cost: (from: L, to: L) -> Int,
    neighbourhood: (pos: L) -> Iterable<L>,
    heuristic: (pos: L) -> Int
): List<L>? {
    data class Entry<L>(
        val node: L,
        val g: Int,
        val f: Int
    )

    val cameFrom = mutableMapOf<L, L>()
    val gScore = mutableMapOf<L, Int>().withDefault { Int.MAX_VALUE }
    val openSet = PriorityQueue<Entry<L>>(compareBy { it.f })

    gScore[start] = 0
    openSet.add(Entry(start, 0, heuristic(start)))

    while (openSet.isNotEmpty()) {
        val (current, g) = openSet.remove()

        if (g != gScore[current]) continue

        if (isGoal(current)) {
            return reconstructPath(cameFrom, current)
        }

        for (neighbour in neighbourhood(current)) {
            val edgeCost = cost(current, neighbour)
            require(edgeCost >= 0)

            val tentativeG = g + edgeCost
            val previousG = gScore[neighbour]

            if (previousG == null || tentativeG < previousG) {
                cameFrom[neighbour] = current
                gScore[neighbour] = tentativeG

                openSet.add(Entry(neighbour, tentativeG, tentativeG + heuristic(neighbour)))
            }
        }
    }
    return null
}

fun String.bold() = "\u001B[1m$this\u001B[0m"
fun String.red() = "\u001B[31m$this\u001B[0m"
fun String.green() = "\u001B[32m$this\u001B[0m"
fun String.yellow() = "\u001B[33m$this\u001B[0m"
fun String.blue() = "\u001B[34m$this\u001B[0m"
fun String.magenta() = "\u001B[35m$this\u001B[0m"
fun String.cyan() = "\u001B[36m$this\u001B[0m"

fun String.boldBg() = "\u001B[1m$this\u001B[0m"
fun String.redBg() = "\u001B[41m$this\u001B[0m"
fun String.greenBg() = "\u001B[42m$this\u001B[0m"
fun String.yellowBg() = "\u001B[43m$this\u001B[0m"
fun String.blueBg() = "\u001B[44m$this\u001B[0m"
fun String.magentaBg() = "\u001B[45m$this\u001B[0m"
fun String.cyanBg() = "\u001B[46m$this\u001B[0m"




fun primeFactors(value: Long): List<Long> {
    var n = value
    val factors = mutableListOf<Long>()
    var i = 2L
    while (i * i <= n) {
        while (n % i == 0L) {
            factors.add(i)
            n /= i
        }
        i++
    }
    if (n > 1) {
        factors.add(n)
    }
    return factors
}

/**
 * Returns the smallest common product of a and b, by first getting the prime factors of a and b.
 */
fun leastCommonMultiple(a: Long, b: Long): Long {
    val factorsA = primeFactors(a)
    val factorsB = primeFactors(b)
    val factorACounts = factorsA.groupBy { it }.mapValues { (_, values) -> values.size }
    val factorBCounts = factorsB.groupBy { it }.mapValues { (_, values) -> values.size }
    val allFactors = factorsA.toSet() + factorsB.toSet()
    return allFactors.map {
        it.toDouble().pow(max(factorACounts.getOrDefault(it, 0), factorBCounts.getOrDefault(it, 0))).toLong()
    }.reduce { x, y -> x * y}
}

suspend fun <E,R> Collection<E>.mapParallel(transform: (E) -> R): List<R> = coroutineScope {
    map { 
        async {
            transform(it)
        }
    }.awaitAll()
}

class Graph<T: Any>(
    val adjacencyMap: Map<T, List<T>>
) {
    val nodes: List<T> get() = adjacencyMap.keys.toList()

    fun getNeighbors(node: T): List<T> = adjacencyMap[node] ?: emptyList()

    fun areNeighbors(a: T, b: T): Boolean {
        return adjacencyMap[a]?.contains(b) ?: false
    }
}

data class DijkstraResult<T: Any>(
    val distances: MutableMap<T, Int>,
    val previous: MutableMap<T, T?>
)

fun <T: Any> dijkstra(graph: Graph<T>, source: T): DijkstraResult<T> {
    val dist = graph.nodes.associateWith { Int.MAX_VALUE }.toMutableMap()
    val prev = graph.nodes.associateWith { null as T? }.toMutableMap()
    val queue = PriorityQueue<T> { a, b -> dist[a]!!.compareTo(dist[b]!!) }
    dist[source] = 0
    queue.add(source)

    while (queue.isNotEmpty()) {
        val next = queue.remove()

        for (neighbor in graph.getNeighbors(next)) {
            val alt = dist[next]!! + 1
            if (alt < dist[neighbor]!!) {
                dist[neighbor] = alt
                prev[neighbor] = next
                queue.add(neighbor)
            }
        }
    }

    return DijkstraResult(dist, prev)
}

fun <T: Any> computeAllDistances(graph: Graph<T>): Map<Pair<T, T>, Int> {
    return runBlocking(Dispatchers.Default) {
        graph.nodes.mapParallel { source ->
            val result = dijkstra(graph, source)
            source to result.distances
        }.flatMap { (source, distances) ->
            distances.map { (target, distance) -> (source to target) to distance }
        }.toMap()
    }
}

fun <T: Any> floydWarschall(graph: Graph<T>): Map<Pair<T, T>, Int> {
    val INF = Int.MAX_VALUE
    val distances = graph.nodes.flatMap { source ->
        graph.nodes.map { target ->
            val dist = if (source == target) {
                0
            } else if (graph.areNeighbors(source, target)) {
                1
            }
            else {
                INF
            }
            (source to target) to dist
        }
    }.toMap().toMutableMap()

    for (k in graph.nodes) {
        for (i in graph.nodes) {
            for (j in graph.nodes) {
                if (distances[i to k] != INF && distances[k to j] != INF) {
                    distances[i to j] = min(distances[i to j]!!, distances[i to k]!! + distances[k to j]!!)
                }
            }
        }
    }

    return distances
}