package com.example.temporalkotlinstarter

import io.temporal.client.WorkflowOptions
import java.util.UUID

fun main() {
    val client = newWorkflowClient()

    val workflow = client.newWorkflowStub(
        GreetingWorkflow::class.java,
        WorkflowOptions.newBuilder()
            .setWorkflowId(UUID.randomUUID().toString())
            .setTaskQueue(TASK_QUEUE)
            .build()
    )

    val result = workflow.greet("world")
    println("Result: $result")
}
