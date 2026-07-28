package com.example.bulkprocessor

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinModule
import io.temporal.client.WorkflowClient
import io.temporal.client.WorkflowClientOptions
import io.temporal.common.converter.DefaultDataConverter
import io.temporal.common.converter.JacksonJsonPayloadConverter
import io.temporal.envconfig.ClientConfigProfile
import io.temporal.envconfig.LoadClientConfigProfileOptions
import io.temporal.serviceclient.WorkflowServiceStubs
import java.io.IOException

// Kotlin data classes (Row, FileProcessingInput) don't have no-arg constructors,
// so Jackson can't deserialize them by default. The KotlinModule teaches Jackson
// to bind to the primary constructor.
private val kotlinAwareDataConverter = DefaultDataConverter.newDefaultInstance()
    .withPayloadConverterOverrides(
        JacksonJsonPayloadConverter(
            ObjectMapper()
                .registerModule(KotlinModule.Builder().build())
                .registerModule(JavaTimeModule()),
        ),
    )

fun newWorkflowClient(): WorkflowClient {
    val profile: ClientConfigProfile = try {
        ClientConfigProfile.load(
            LoadClientConfigProfileOptions.newBuilder()
                .setConfigFileProfile("gaurav")
                .build(),
        )
    } catch (e: IOException) {
        throw RuntimeException("Failed to load client configuration", e)
    }
    val service = WorkflowServiceStubs.newServiceStubs(profile.toWorkflowServiceStubsOptions())
    val opts = WorkflowClientOptions.newBuilder(profile.toWorkflowClientOptions())
        .setDataConverter(kotlinAwareDataConverter)
        .build()
    return WorkflowClient.newInstance(service, opts)
}
