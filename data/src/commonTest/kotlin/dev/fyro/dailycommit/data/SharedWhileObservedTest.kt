package dev.fyro.dailycommit.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedWhileObservedTest {
    private val source = MutableStateFlow(0)
    private var starts = 0
    private val counted =
        flow {
            starts++
            emitAll(source)
        }

    @Test
    fun observersShareOneRunUntilTheLastOneLeaves() =
        runTest {
            val shared = counted.sharedWhileObserved(backgroundScope)
            val seen = List(3) { mutableListOf<Int>() }
            val observers = seen.map { values -> launch { shared.collect { values += it } } }
            runCurrent()
            source.value = 1
            runCurrent()

            assertEquals(List(3) { listOf(0, 1) }, seen)
            assertEquals(1, starts)

            observers.dropLast(1).forEach { it.cancel() }
            runCurrent()
            assertEquals(1, shared.first())
            assertEquals(1, starts)

            observers.last().cancel()
            runCurrent()
            assertEquals(1, shared.first())
            assertEquals(2, starts)
        }

    @Test
    fun failureReachesEveryObserverAndTheNextOneStartsAgain() =
        runTest {
            var fails = true
            val shared =
                flow {
                    emit(1)
                    source.first { it == 1 }
                    if (fails) error("Broken")
                    emit(2)
                }.sharedWhileObserved(backgroundScope)
            val seen = List(2) { mutableListOf<Int>() }
            val failures = seen.map { values -> async { runCatching { shared.collect { values += it } } } }
            runCurrent()

            source.value = 1

            assertEquals(List(2) { "Broken" }, failures.awaitAll().map { it.exceptionOrNull()?.message })
            assertEquals(List(2) { listOf(1) }, seen)

            fails = false
            assertEquals(2, shared.first { it == 2 })
        }

    @Test
    fun observerThatComesLaterNeverGetsAnOldValue() =
        runTest {
            val shared = source.sharedWhileObserved(CoroutineScope(Dispatchers.Default))
            for (value in 1..500) {
                source.value = value
                assertEquals(listOf(value, value), List(2) { async { shared.first() } }.awaitAll())
            }
        }
}
