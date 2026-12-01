package com.example.dotline.game

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlin.random.Random

class PuzzlePreparer(
    private val scope: CoroutineScope,
    random: Random,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    class Prepared(val puzzle: Puzzle, val level: Level)

    private val kinds = Puzzle.sizes.flatMap { size -> Difficulty.entries.map { size to it } }
    private val seeds = kinds.associateWith { Random(random.nextLong()) }
    private val randomDifficulties = Random(random.nextLong())
    private val fillOrder = Puzzle.sizes.flatMap { size -> listOf(Difficulty.Hard, Difficulty.Medium, Difficulty.Easy).map { size to it } }
    private val ready = mutableMapOf<Pair<Int, Difficulty>, Deferred<Prepared>>()
    private var current = kinds.first()
    private var filling: Job? = null

    fun nextSeed(size: Int, difficulty: Difficulty): Long = seeds.getValue(size to difficulty).nextLong()

    fun randomDifficulty(): Difficulty = Difficulty.entries[randomDifficulties.nextInt(Difficulty.entries.size)]

    fun isReady(size: Int, difficulty: Difficulty): Boolean = ready[size to difficulty]?.isCompleted == true

    fun start(size: Int, difficulty: Difficulty) {
        current = size to difficulty
        if (filling?.isActive == true) return
        filling = scope.launch {
            while (true) {
                val next = (listOf(current) + fillOrder).firstOrNull { it !in ready } ?: break
                val prepared = prepare(next)
                ready[next] = prepared
                prepared.await()
            }
        }
    }

    suspend fun take(size: Int, difficulty: Difficulty): Prepared {
        val prepared = (ready.remove(size to difficulty) ?: prepare(size to difficulty)).await()
        start(size, difficulty)
        return prepared
    }

    private fun prepare(kind: Pair<Int, Difficulty>): Deferred<Prepared> {
        val (size, difficulty) = kind
        val seed = nextSeed(size, difficulty)
        return scope.async(dispatcher, start = CoroutineStart.LAZY) {
            Prepared(Puzzle(size, seed, difficulty), LevelGenerator.generate(size, Random(seed), difficulty))
        }
    }
}
