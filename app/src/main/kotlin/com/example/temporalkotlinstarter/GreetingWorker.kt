package com.example.temporalkotlinstarter

import io.temporal.worker.WorkerFactory

const val TASK_QUEUE = "sample-task-queue"

fun main() {
    val client = newWorkflowClient()
    val factory = WorkerFactory.newInstance(client)

    val worker = factory.newWorker(TASK_QUEUE)
    worker.registerWorkflowImplementationTypes(GreetingWorkflowImpl::class.java)
    worker.registerActivitiesImplementations(GreetActivitiesImpl())

    factory.start()
    println("Worker started, polling task queue: $TASK_QUEUE")
}
