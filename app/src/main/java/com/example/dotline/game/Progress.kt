package com.example.dotline.game

data class Progress(val level: Level, val path: List<Int> = emptyList()) {

    val head: Int? get() = path.lastOrNull()

    val reachedNumber: Int get() = path.count { it in level.numbers }

    val isSolved: Boolean
        get() = path.size == level.cellCount && head == level.cellOf(level.maxNumber)

    fun press(cell: Int): Progress {
        val index = path.indexOf(cell)
        if (index >= 0) return copy(path = path.subList(0, index + 1))
        if (path.isEmpty()) {
            return if (level.numbers[cell] == 1) copy(path = listOf(cell)) else this
        }
        return dragTo(cell)
    }

    fun dragTo(cell: Int): Progress {
        if (path.isEmpty()) return press(cell)
        val index = path.indexOf(cell)
        if (index >= 0) return copy(path = path.subList(0, index + 1))
        var current = this
        while (current.head != cell) {
            val head = current.head!!
            val dr = level.row(cell) - level.row(head)
            val dc = level.col(cell) - level.col(head)
            val rowStep = head + Integer.signum(dr) * level.size
            val colStep = head + Integer.signum(dc)
            val first = if (Math.abs(dr) >= Math.abs(dc)) rowStep else colStep
            val second = if (Math.abs(dr) >= Math.abs(dc)) colStep else rowStep
            val next = when {
                first != head && current.canExtend(first) -> first
                second != head && current.canExtend(second) -> second
                else -> return current
            }
            current = current.copy(path = current.path + next)
        }
        return current
    }

    fun undo(): Progress = if (path.size > 1) copy(path = path.dropLast(1)) else this

    fun clear(): Progress = copy(path = emptyList())

    fun hint(): Progress {
        val solution = level.solution
        var correct = 0
        while (correct < path.size && path[correct] == solution[correct]) correct++
        return copy(path = solution.subList(0, minOf(correct + 1, solution.size)))
    }

    fun canExtend(cell: Int): Boolean {
        val head = head ?: return false
        if (cell !in 0 until level.cellCount) return false
        if (!level.isAdjacent(head, cell)) return false
        if (level.hasWall(head, cell)) return false
        if (cell in path) return false
        if (level.numbers[head] == level.maxNumber) return false
        val number = level.numbers[cell]
        return number == null || number == reachedNumber + 1
    }
}
