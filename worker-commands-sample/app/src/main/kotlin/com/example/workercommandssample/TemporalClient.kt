package com.example.workercommandssample

import io.temporal.client.WorkflowClient
import io.temporal.envconfig.ClientConfigProfile
import io.temporal.envconfig.LoadClientConfigProfileOptions
import io.temporal.serviceclient.WorkflowServiceStubs
import java.io.IOException

private val gauravProfile = LoadClientConfigProfileOptions.newBuilder()
//    .setConfigFileProfile("gaurav")
    .build()

fun newWorkflowClient(): WorkflowClient {
    val profile: ClientConfigProfile = try {
        ClientConfigProfile.load(gauravProfile)
    } catch (e: IOException) {
        throw RuntimeException("Failed to load client configuration", e)
    }
    val service = WorkflowServiceStubs.newServiceStubs(profile.toWorkflowServiceStubsOptions())
    return WorkflowClient.newInstance(service, profile.toWorkflowClientOptions())
}
