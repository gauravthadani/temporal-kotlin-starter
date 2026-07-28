package com.example.bulkprocessor

import io.temporal.client.WorkflowClient
import io.temporal.client.WorkflowOptions
import java.io.File

fun main(args: Array<String>) {
    val client = newWorkflowClient()

    val fileRef = args.firstOrNull() ?: "data/sample-rows.csv"
    val absPath = File(fileRef).absolutePath

    val input = FileProcessingInput(
        fileRef = fileRef,
        batchSize = 100,
        itersBeforeContinueAsNew = 10,
    )

    val workflow = client.newWorkflowStub(
        FileProcessingWorkflow::class.java,
        WorkflowOptions.newBuilder()
            .setWorkflowId("file-${File(fileRef).nameWithoutExtension}")
            .setTaskQueue(FILE_TASK_QUEUE)
            .build(),
    )

    val execution = WorkflowClient.start(workflow::processFile, input)
    println("Started FileProcessingWorkflow id=${execution.workflowId} runId=${execution.runId}")
    println("File: $absPath")
    println("Config: batchSize=${input.batchSize}, itersBeforeCAN=${input.itersBeforeContinueAsNew}")
}
