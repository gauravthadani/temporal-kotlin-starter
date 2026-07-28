package com.example.bulkprocessor

import io.temporal.worker.WorkerFactory
import io.temporal.worker.WorkerOptions
import java.util.concurrent.TimeUnit

fun main() {
    val client = newWorkflowClient()
    val factory = WorkerFactory.newInstance(client)

    // File-processing worker: one workflow at a time, low poller count. This side
    // just kicks off row workflows — it's not on the hot path.
    val fileWorker = factory.newWorker(
        FILE_TASK_QUEUE,
        WorkerOptions.newBuilder()
            .setMaxConcurrentWorkflowTaskPollers(50)
            .setMaxConcurrentActivityTaskPollers(50)
            .build(),
    )
    fileWorker.registerWorkflowImplementationTypes(FileProcessingWorkflowImpl::class.java)
    fileWorker.registerActivitiesImplementations(FileActivitiesImpl(client))

    // Row-processing worker: this is where the throughput lives. Tune pollers
    // and execution slots here when chasing the 500 APS target.
    val rowWorker = factory.newWorker(
        ROW_TASK_QUEUE,
        WorkerOptions.newBuilder()
            .setMaxConcurrentWorkflowTaskPollers(50)
            .setMaxConcurrentActivityTaskPollers(50)
            .setMaxConcurrentWorkflowTaskExecutionSize(200)
            .setMaxConcurrentActivityExecutionSize(200)
            .build(),
    )
    rowWorker.registerWorkflowImplementationTypes(RowWorkflowImpl::class.java)
    rowWorker.registerActivitiesImplementations(RowActivitiesImpl())

    Runtime.getRuntime().addShutdownHook(Thread {
        System.err.println("Shutdown signal received — stopping worker factory...")
        try {
            factory.shutdown()
            factory.awaitTermination(30, TimeUnit.SECONDS)
            System.err.println("Worker factory shutdown complete.")
        } catch (e: Exception) {
            System.err.println("shutdown failed: ${e.message}")
            throw e
        }
    })

    factory.start()
    System.err.println("Workers started on [$FILE_TASK_QUEUE, $ROW_TASK_QUEUE]")
}
