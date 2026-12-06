import kotlin.collections.fold
import kotlin.collections.minBy

// https://adventofcode.com/2026/day/6

fun part1(input: List<String>): Int? {
    val adjacencyMap = mutableMapOf<Int, MutableList<Int>>()
    input.forEach {
        val (nodeString,neighborList) = it.split("-")
        val neighbors = neighborList.split(",").map { it.toInt() }
        val node = nodeString.toInt()
        adjacencyMap.getOrPut(node) { mutableListOf() }.addAll(neighbors)
        neighbors.forEach { neighbor ->
            adjacencyMap.getOrPut(neighbor) { mutableListOf() }.add(node)
        }
    }
    val graph = Graph(adjacencyMap)

    val distances = computeAllDistances(graph)

    val corners = graph.nodes.filter { graph.getNeighbors(it).size == 2 }

    val middle = graph.nodes.single {
        val cornerDists = corners.map { corner -> distances[it to corner]!! }
        cornerDists.distinct().size == 1
    }

    return middle
}

fun part2Core(input: List<String>, seeds: Map<Int, Vector2>, target: Int): String {
    val adjacencyMap = mutableMapOf<Int, MutableList<Int>>()
    input.forEach {
        val (nodeString,neighborList) = it.split("-")
        val neighbors = neighborList.split(",").map { it.toInt() }
        val node = nodeString.toInt()
        adjacencyMap.getOrPut(node) { mutableListOf() }.addAll(neighbors)
        neighbors.forEach { neighbor ->
            adjacencyMap.getOrPut(neighbor) { mutableListOf() }.add(node)
        }
    }
    val graph = Graph(adjacencyMap)

    val distances = computeAllDistances(graph)

    val corners = graph.nodes.filter { graph.getNeighbors(it).size == 2 }

    val cornerCentroids = corners.map { corner ->
        val maxDistance = seeds.maxOf { (seed, _) -> distances[corner to seed]!! } + 1
        val (weight, sum) = seeds.map { (seed, coord) ->
            val weight = 1.0 - (distances[corner to seed]!!.toDouble() / maxDistance)
            weight to weight * coord.toVector2D()
        }.reduce { acc, pair ->
            acc.first + pair.first to acc.second + pair.second
        }
        val centroid = sum / weight
        corner to centroid
    }

    val top = cornerCentroids.sortedBy { it.second.y }.take(2)
    val bottom = cornerCentroids.sortedBy { it.second.y }.takeLast(2)

    val (topLeft, topRight) = top.sortedBy { it.second.x }.map { it.first }
    val (bottomLeft, bottomRight) = bottom.sortedBy { it.second.x }.map { it.first }

    fun getVerticalDist(id: Int): Int {
        val verticalDist = distances[id to topLeft]!! + distances[id to topRight]!!
        return verticalDist
    }

    fun getHorizontalDist(id: Int): Int {
        val horizontalDist = distances[id to topLeft]!! + distances[id to bottomLeft]!!
        return horizontalDist
    }

    val coords = seeds.toMutableMap()

    val open = seeds.keys.toMutableSet()

    while (open.isNotEmpty()) {
        val next = open.first()
        open.remove(next)
        val coord = coords[next]!!
        val neighbors = graph.getNeighbors(next)
        val verticalDist = getVerticalDist(next)
        val horizontalDist = getHorizontalDist(next)

        neighbors.forEach { neighbor ->
            if (!coords.contains(neighbor)) {
                open.add(neighbor)
                val neighborVerticalDist = getVerticalDist(neighbor)
                val neighborHorizontalDist = getHorizontalDist(neighbor)
                val dx = when {
                    neighborHorizontalDist > horizontalDist -> 1
                    neighborHorizontalDist < horizontalDist -> -1
                    else -> 0
                }
                val dy = when {
                    neighborVerticalDist > verticalDist -> 1
                    neighborVerticalDist < verticalDist -> -1
                    else -> 0
                }
                coords[neighbor] = coord + Vector2(dx, dy)
            }
        }
    }

//    coords.entries.printlnEach()

    val (x,y) = coords[target]!!
    return "$x,$y"
}

