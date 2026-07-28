package com.example.bulkprocessor

import io.temporal.activity.ActivityOptions
import io.temporal.common.RetryOptions
import io.temporal.workflow.Workflow
import io.temporal.workflow.WorkflowInterface
import io.temporal.workflow.WorkflowMethod
import java.time.Duration

@WorkflowInterface
interface RowWorkflow {
    @WorkflowMethod
    fun processRow(row: Row)
}

class RowWorkflowImpl : RowWorkflow {

    private val activities = Workflow.newActivityStub(
        RowActivities::class.java,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofSeconds(30))
            .setRetryOptions(
                RetryOptions.newBuilder()
                    .setInitialInterval(Duration.ofSeconds(1))
                    .setMaximumInterval(Duration.ofSeconds(30))
                    .setBackoffCoefficient(2.0)
                    .setMaximumAttempts(3)
                    .build(),
            )
            .build(),
    )

    override fun processRow(row: Row) {
        val validated = activities.validate(row)
        val enriched = activities.enrich(validated)
        val transformed = activities.transform(enriched)
        activities.persist(transformed)
        activities.sendNotification(transformed)
        activities.audit(transformed)

    }
}
