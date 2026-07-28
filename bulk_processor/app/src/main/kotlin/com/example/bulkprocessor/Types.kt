package com.example.bulkprocessor

const val FILE_TASK_QUEUE = "file-processing-tq"
const val ROW_TASK_QUEUE = "row-processing-tq"

data class Row(
    val id: Long,
    val payload: String,
)

data class FileProcessingInput(
    val fileRef: String,
    val batchSize: Int,
    val itersBeforeContinueAsNew: Int,
    val rowTaskQueue: String = ROW_TASK_QUEUE,
    // Byte offset into the file (not row count) so each readBatch is O(size)
    // regardless of how far we've read — scales to hundreds of thousands of rows.
    val byteOffset: Long = 0L,
    val startedSoFar: Long = 0L,
)
