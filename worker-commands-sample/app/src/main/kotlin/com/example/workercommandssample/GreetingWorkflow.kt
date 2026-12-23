package com.example.workercommandssample

import io.temporal.activity.ActivityCancellationType
import io.temporal.activity.ActivityOptions
import io.temporal.workflow.Workflow
import io.temporal.workflow.WorkflowInterface
import io.temporal.workflow.WorkflowMethod
import java.time.Duration

@WorkflowInterface
interface GreetingWorkflow {
    @WorkflowMethod
    fun greet(name: String): String
}

class GreetingWorkflowImpl : GreetingWorkflow {

    // Activities are non-deterministic (I/O, side effects) and must never run
    // directly in workflow code — the workflow only talks to a stub.
    private val activities = Workflow.newActivityStub(
        GreetActivities::class.java,
        ActivityOptions.newBuilder()
            .setStartToCloseTimeout(Duration.ofSeconds(30))
            .setHeartbeatTimeout(Duration.ofSeconds(5))
            .setCancellationType(ActivityCancellationType.WAIT_CANCELLATION_COMPLETED)
            .build(),
    )

    override fun greet(name: String): String = activities.greet(name)
}
