package com.example.workercommandssample

import io.temporal.activity.Activity
import io.temporal.activity.ActivityInterface
import io.temporal.activity.ActivityMethod
import io.temporal.client.ActivityCanceledException
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

@ActivityInterface
interface GreetActivities {
    @ActivityMethod
    fun greet(name: String): String
}

class GreetActivitiesImpl : GreetActivities {
    // Heartbeat-based cancellation: without worker commands, the cancel only arrives in a
    // heartbeat response, and the next heartbeat() call throws ActivityCanceledException.
//    override fun greet(name: String): String {
//        val ctx = Activity.getExecutionContext()
//        val start = ctx.getHeartbeatDetails(Int::class.java).orElse(0)
//        for (i in start until 20) {
//            Thread.sleep(1_000)
//            ctx.heartbeat(i + 1)
//        }
//        return doWork(name)
//    }

    //    Worker-command version (no heartbeats needed).
    override fun greet(name: String): String {
        val ctx = Activity.getExecutionContext()
        return try {
            runBlocking {
                val job = coroutineContext.job
                ctx.cancellationToken.onCancel { job.cancel(CancellationException("")) }.use {
                    delay(20.seconds)
                    doWork(name)
                }
            }
        } catch (e: CancellationException) {
            // Report it as a cancel only if Temporal requested one; otherwise let it fail normally.
            if (ctx.cancellationToken.isCancellationRequested) throw ActivityCanceledException(ctx.info, e)
            throw e
        }
    }

    private fun doWork(name: String): String {
        return "Hello, $name!"
    }
}
