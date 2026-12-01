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

    private val seeds = Puzzle.sizes.associateWith { Random(random.nextLong()) }
    private val ready = mutableMapOf<Int, Deferred<Prepared>>()
    private var currentSize = Puzzle.sizes.first()
    private var filling: Job? = null

    fun nextSeed(size: Int): Long = seeds.getValue(size).nextLong()

    fun isReady(size: Int): Boolean = ready[size]?.isCompleted == true

    fun start(size: Int) {
        currentSize = size
        if (filling?.isActive == true) return
        filling = scope.launch {
            while (true) {
                val next = (listOf(currentSize) + Puzzle.sizes).firstOrNull { it !in ready } ?: break
                val prepared = prepare(next)
                ready[next] = prepared
                prepared.await()
            }
        }
    }

    suspend fun take(size: Int): Prepared {
        val prepared = (ready.remove(size) ?: prepare(size)).await()
        start(size)
        return prepared
    }

    private fun prepare(size: Int): Deferred<Prepared> {
        val seed = nextSeed(size)
        return scope.async(dispatcher, start = CoroutineStart.LAZY) {
            Prepared(Puzzle(size, seed), LevelGenerator.generate(size, Random(seed)))
        }
    }
}
