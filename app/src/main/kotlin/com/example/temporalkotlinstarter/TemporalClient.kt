package com.example.temporalkotlinstarter

import io.temporal.client.WorkflowClient
import io.temporal.envconfig.ClientConfigProfile
import io.temporal.serviceclient.WorkflowServiceStubs
import java.io.IOException

fun newWorkflowClient(): WorkflowClient {
    val profile: ClientConfigProfile = try {
        ClientConfigProfile.load()
    } catch (e: IOException) {
        throw RuntimeException("Failed to load client configuration", e)
    }
    val service = WorkflowServiceStubs.newServiceStubs(profile.toWorkflowServiceStubsOptions())
    return WorkflowClient.newInstance(service, profile.toWorkflowClientOptions())
}
