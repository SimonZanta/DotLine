package com.example.dotline.game

object Solver {

    class Result(val solutions: List<List<Int>>, val gaveUp: Boolean)

    // Returns the number of solutions, stopping at `limit`. A search that runs past
    // `maxSteps` also returns `limit`, so the generator treats it as "not unique".
    fun countSolutions(
        size: Int,
        numbers: Map<Int, Int>,
        limit: Int,
        walls: Set<Pair<Int, Int>> = emptySet(),
        maxSteps: Int = 300_000,
    ): Int {
        val result = solve(size, numbers, limit, walls, maxSteps)
        return if (result.gaveUp) limit else result.solutions.size
    }

    fun solve(
        size: Int,
        numbers: Map<Int, Int>,
        limit: Int,
        walls: Set<Pair<Int, Int>> = emptySet(),
        maxSteps: Int = 300_000,
    ): Result {
        val search = Search(size, numbers, limit, walls, maxSteps)
        val start = numbers.entries.first { it.value == 1 }.key
        search.visited[start] = true
        search.path.add(start)
        search.dfs(start, 1, 2)
        return Result(search.solutions, search.steps > maxSteps)
    }

    private class Search(
        val size: Int,
        val numbers: Map<Int, Int>,
        val limit: Int,
        val walls: Set<Pair<Int, Int>>,
        val maxSteps: Int,
    ) {
        val total = size * size
        val maxNumber = numbers.values.max()
        val endCell = numbers.entries.first { it.value == maxNumber }.key
        val visited = BooleanArray(total)
        val neighbors = Array(total) { cell ->
            Level.neighbors(cell, size).filter { Pair(minOf(cell, it), maxOf(cell, it)) !in walls }
        }
        val path = ArrayList<Int>()
        val solutions = ArrayList<List<Int>>()
        val found get() = solutions.size
        var steps = 0

        fun dfs(head: Int, count: Int, next: Int) {
            if (found >= limit || steps > maxSteps) return
            steps++
            if (count == total) {
                if (head == endCell) solutions.add(path.toList())
                return
            }
            for (nb in neighbors[head]) {
                if (visited[nb]) continue
                val number = numbers[nb]
                if (number != null && number != next) continue
                if (nb == endCell && count + 1 != total) continue
                visited[nb] = true
                path.add(nb)
                if (isStillSolvable(nb, count + 1)) {
                    dfs(nb, count + 1, if (number != null) next + 1 else next)
                }
                path.removeAt(path.size - 1)
                visited[nb] = false
                if (found >= limit) return
            }
        }

        private fun isStillSolvable(head: Int, count: Int): Boolean {
            if (count == total) return true
            for (cell in 0 until total) {
                if (visited[cell] || cell == endCell) continue
                var free = 0
                for (nb in neighbors[cell]) {
                    if (!visited[nb] || nb == head) free++
                }
                if (free < 2) return false
            }
            val seen = BooleanArray(total)
            val stack = ArrayDeque<Int>()
            stack.add(head)
            seen[head] = true
            var reached = 0
            while (stack.isNotEmpty()) {
                val cell = stack.removeLast()
                for (nb in neighbors[cell]) {
                    if (!seen[nb] && !visited[nb]) {
                        seen[nb] = true
                        reached++
                        stack.add(nb)
                    }
                }
            }
            return reached == total - count
        }
    }
}
