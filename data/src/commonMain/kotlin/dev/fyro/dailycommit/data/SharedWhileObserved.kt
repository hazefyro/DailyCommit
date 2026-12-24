package dev.fyro.dailycommit.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.job
import kotlinx.coroutines.plus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Runs this flow once in [scope] for all observers at the same time, and stops it when the last one leaves.
 *
 * Unlike `shareIn` with `WhileSubscribed`, an observer that comes after that never gets an old value: its
 * collection starts the flow again.
 */
internal fun <T> Flow<T>.sharedWhileObserved(scope: CoroutineScope): Flow<T> {
    val source = conflate()
    val mutex = Mutex()
    var active: SharedRun<T>? = null

    return flow {
        val run =
            mutex.withLock {
                val run = active ?: SharedRun(source, scope).also { active = it }
                run.observers++
                run
            }
        try {
            emitAll(run.values)
        } finally {
            withContext(NonCancellable) {
                val isLast =
                    mutex.withLock {
                        run.observers--
                        (run.observers == 0).also { if (it) active = null }
                    }
                if (isLast) run.job.cancelAndJoin()
            }
        }
    }
}

private class SharedRun<T>(
    source: Flow<T>,
    scope: CoroutineScope,
) {
    val job = Job(scope.coroutineContext.job)
    val values: SharedFlow<T> = source.shareIn(scope + job, SharingStarted.Eagerly, replay = 1)
    var observers = 0
}
