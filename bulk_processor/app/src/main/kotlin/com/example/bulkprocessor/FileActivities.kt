package com.example.bulkprocessor

import io.temporal.activity.ActivityInterface
import io.temporal.activity.ActivityMethod
import io.temporal.api.workflowservice.v1.CountWorkflowExecutionsRequest
import io.temporal.client.WorkflowClient
import io.temporal.client.WorkflowOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.RandomAccessFile

data class ReadBatchInput(
    val fileRef: String,
    val byteOffset: Long,
    val size: Int,
)

data class ReadBatchResult(
    val rows: List<Row>,
    val nextByteOffset: Long,
)

data class StartRowWorkflowsInput(
    val rows: List<Row>,
    val rowTaskQueue: String,
    val fileName: String,
)

data class CountRunningInput(
    val workflowIdPrefix: String,
)

@ActivityInterface
interface FileActivities {
    @ActivityMethod
    fun readBatch(input: ReadBatchInput): ReadBatchResult

    @ActivityMethod
    fun startRowWorkflows(input: StartRowWorkflowsInput): Int

    @ActivityMethod
    fun countRunningWorkflows(input: CountRunningInput): Long
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FileActivitiesImpl(
    private val client: WorkflowClient,
    startParallelism: Int = 50,
) : FileActivities {

    // A capped view of Dispatchers.IO so this activity can't monopolize the
    // whole shared IO pool. Sized larger than CPU count because each coroutine
    // spends most of its time blocked on a gRPC round-trip.
    private val startDispatcher = Dispatchers.IO.limitedParallelism(startParallelism)

    override fun readBatch(input: ReadBatchInput): ReadBatchResult {
        val file = File(input.fileRef)
        if (!file.exists()) {
            throw IllegalArgumentException("File not found: ${file.absolutePath} (cwd=${System.getProperty("user.dir")})")
        }
        val rows = ArrayList<Row>(input.size)
        RandomAccessFile(file, "r").use { raf ->
            raf.seek(input.byteOffset)
            // Skip the CSV header on the first call (byteOffset == 0).
            if (input.byteOffset == 0L) {
                raf.readLine() ?: return ReadBatchResult(emptyList(), raf.filePointer)
            }
            repeat(input.size) {
                val line = raf.readLine() ?: return ReadBatchResult(rows, raf.filePointer)
                val parts = line.split(",", limit = 2)
                rows.add(Row(id = parts[0].toLong(), payload = parts.getOrElse(1) { "" }))
            }
            return ReadBatchResult(rows, raf.filePointer)
        }
    }

    override fun startRowWorkflows(input: StartRowWorkflowsInput): Int = runBlocking {
        input.rows.map { row ->
            async(startDispatcher) {
                val stub = client.newWorkflowStub(
                    RowWorkflow::class.java,
                    WorkflowOptions.newBuilder()
                        .setWorkflowId("${input.fileName}/row-${row.id}")
                        .setTaskQueue(input.rowTaskQueue)
                        .build(),
                )
                WorkflowClient.start(stub::processRow, row)
            }
        }.awaitAll()
        input.rows.size
    }

    override fun countRunningWorkflows(input: CountRunningInput): Long {
        val query = "WorkflowId STARTS_WITH '${input.workflowIdPrefix}' AND ExecutionStatus = 'Running'"
        val request = CountWorkflowExecutionsRequest.newBuilder()
            .setNamespace(client.options.namespace)
            .setQuery(query)
            .build()
        return client.workflowServiceStubs.blockingStub()
            .countWorkflowExecutions(request)
            .count
    }
}
