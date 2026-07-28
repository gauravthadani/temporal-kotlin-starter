package com.example.bulkprocessor

import io.temporal.activity.ActivityOptions
import io.temporal.workflow.Workflow
import io.temporal.workflow.WorkflowInterface
import io.temporal.workflow.WorkflowMethod
import java.time.Duration

@WorkflowInterface
interface FileProcessingWorkflow {
    @WorkflowMethod
    fun processFile(input: FileProcessingInput)
}

class FileProcessingWorkflowImpl : FileProcessingWorkflow {

    private val fileActivities = Workflow.newActivityStub(
        FileActivities::class.java,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofMinutes(5))
            .build(),
    )

    override fun processFile(input: FileProcessingInput) {
        var byteOffset = input.byteOffset
        var startedTotal = input.startedSoFar

        repeat(input.itersBeforeContinueAsNew) {
            val result = fileActivities.readBatch(
                ReadBatchInput(
                    fileRef = input.fileRef,
                    byteOffset = byteOffset,
                    size = input.batchSize,
                ),
            )
            when {
                result.rows.isEmpty() -> {
                    waitForCompletion(startedTotal, input)
                    return
                }
                else -> {
                    fileActivities.startRowWorkflows(
                        StartRowWorkflowsInput(
                            rows = result.rows, rowTaskQueue = input.rowTaskQueue,
                            fileName = input.fileRef
                        ),
                    )
                    byteOffset = result.nextByteOffset
                    startedTotal += result.rows.size
                }
            }
        }

        // Reset history by continuing as new with the checkpointed byte offset.
        Workflow.continueAsNew(input.copy(byteOffset = byteOffset, startedSoFar = startedTotal))
    }

    private fun waitForCompletion(startedTotal: Long, input: FileProcessingInput) {
        val log = Workflow.getLogger(FileProcessingWorkflowImpl::class.java)
        log.info("File exhausted. Waiting on row workflows to finish. Total started: $startedTotal")
        val prefix = "${input.fileRef}/row-"
        while (true) {
            val running = fileActivities.countRunningWorkflows(CountRunningInput(prefix))
            if (running == 0L) break
            log.info("$running row workflows still running under prefix '$prefix'")
            Workflow.sleep(Duration.ofSeconds(10))
        }
        log.info("All row workflows finished. Total started: $startedTotal")
        return
    }
}
