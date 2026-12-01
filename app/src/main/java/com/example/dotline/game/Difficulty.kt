package com.example.dotline.game

enum class Difficulty { Easy, Medium, Hard }

object DifficultyGrader {

    class Result(val difficulty: Difficulty, val temptingWrongCell: Int?)

    fun grade(level: Level): Result = HumanSolver(level).solve()

    fun reach(level: Level, target: Difficulty): Level? {
        val position = IntArray(level.cellCount)
        level.solution.forEachIndexed { index, cell -> position[cell] = index }
        val checkpoints = level.numbers.keys.map { position[it] }.toSortedSet()
        val limit = when (target) {
            Difficulty.Easy -> level.cellCount / 3
            Difficulty.Medium -> level.cellCount / 4
            Difficulty.Hard -> level.cellCount
        }
        var current = level
        while (true) {
            if (current.maxNumber > limit) return null
            val result = grade(current)
            if (result.difficulty == target) return current
            if (result.difficulty < target) return null
            val wrongCell = result.temptingWrongCell ?: return null
            if (!checkpoints.add(position[wrongCell])) return null
            current = Level(
                level.size,
                checkpoints.withIndex().associate { (rank, index) -> level.solution[index] to rank + 1 },
                level.solution,
                level.walls,
            )
        }
    }

    private class HumanSolver(val level: Level) {
        val total = level.cellCount
        val end = level.cellOf(level.maxNumber)
        val visited = BooleanArray(total)
        val neighbors = Array(total) { cell -> Level.neighbors(cell, level.size).filter { !level.hasWall(cell, it) } }

        fun solve(): Result {
            val solution = level.solution
            var head = solution[0]
            visited[head] = true
            var count = 1
            var next = 2
            var planningSteps = 0
            var guesses = 0
            var firstPlanTempting: Int? = null
            var firstGuessTempting: Int? = null
            while (count < total) {
                var candidates = legalMoves(head, next, count)
                var tier = 1
                if (candidates.size > 1) {
                    tier = 2
                    candidates = candidates.filter { keepsBoardSolvable(it, count) }
                }
                val tempting = candidates.firstOrNull { it != solution[count] }
                if (candidates.size > 1) {
                    tier = 3
                    candidates = candidates.filter { cell ->
                        visited[cell] = true
                        val survives = survivesForcedMoves(cell, nextAfter(cell, next), count + 1, 8)
                        visited[cell] = false
                        survives
                    }
                }
                if (candidates.size != 1 || candidates[0] != solution[count]) {
                    guesses++
                    if (firstGuessTempting == null) firstGuessTempting = tempting
                } else if (tier == 3) {
                    planningSteps++
                    if (firstPlanTempting == null) firstPlanTempting = tempting
                }
                head = solution[count]
                visited[head] = true
                next = nextAfter(head, next)
                count++
            }
            val difficulty = when {
                guesses > 0 || planningSteps >= (total - 1) * 0.15 -> Difficulty.Hard
                planningSteps > (total - 1) * 0.05 -> Difficulty.Medium
                else -> Difficulty.Easy
            }
            return Result(difficulty, firstGuessTempting ?: firstPlanTempting)
        }

        fun legalMoves(head: Int, next: Int, count: Int) = neighbors[head].filter { cell ->
            !visited[cell] &&
                (level.numbers[cell] == null || level.numbers[cell] == next) &&
                (cell != end || count + 1 == total)
        }

        fun nextAfter(cell: Int, next: Int) = if (level.numbers[cell] != null) next + 1 else next

        fun keepsBoardSolvable(cell: Int, count: Int): Boolean {
            if (count + 1 == total) return true
            visited[cell] = true
            try {
                for (other in 0 until total) {
                    if (visited[other] || other == end) continue
                    if (neighbors[other].count { !visited[it] || it == cell } < 2) return false
                }
                val seen = BooleanArray(total)
                val stack = ArrayDeque<Int>()
                stack.add(cell)
                seen[cell] = true
                var reached = 0
                while (stack.isNotEmpty()) {
                    for (neighbor in neighbors[stack.removeLast()]) {
                        if (!seen[neighbor] && !visited[neighbor]) {
                            seen[neighbor] = true
                            reached++
                            stack.add(neighbor)
                        }
                    }
                }
                return reached == total - count - 1
            } finally {
                visited[cell] = false
            }
        }

        fun survivesForcedMoves(head: Int, next: Int, count: Int, depth: Int): Boolean {
            if (count == total || depth == 0) return true
            val moves = legalMoves(head, next, count).filter { keepsBoardSolvable(it, count) }
            if (moves.isEmpty()) return false
            if (moves.size > 1) return true
            val move = moves[0]
            visited[move] = true
            val survives = survivesForcedMoves(move, nextAfter(move, next), count + 1, depth - 1)
            visited[move] = false
            return survives
        }
    }
}
