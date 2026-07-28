plugins {
    kotlin("jvm") version "2.4.10"
    application
}

repositories {
    mavenCentral()
}

//val temporalSdkVersion = "1.+"
val temporalSdkVersion = "1.34.0"

dependencies {
    // Temporal Java SDK (used directly from Kotlin — no Kotlin-specific SDK needed)
    implementation("io.temporal:temporal-sdk:$temporalSdkVersion")

    // Loads client config (address, namespace, TLS, API key) from the default
    // Temporal profile — TOML config file or TEMPORAL_* env vars. Same code
    // path works for local dev and Temporal Cloud.
    implementation("io.temporal:temporal-envconfig:$temporalSdkVersion")

    // Jackson Kotlin module — needed for the SDK's default JSON payload converter
    // to deserialize Kotlin data classes (Row, FileProcessingInput).
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")

    // Coroutines — used inside FileActivitiesImpl to fan out row-workflow
    // starts concurrently via async/awaitAll on Dispatchers.IO.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")

    // Kotlin standard test support
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    // Default `./gradlew run` / `installDist` target — points at the worker.
    // Use the dedicated runWorker / runStarter tasks below to be explicit.
    mainClass.set("com.example.bulkprocessor.WorkerKt")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.register<JavaExec>("runWorker") {
    group = "application"
    description = "Starts the bulk-processing worker (registers both task queues)."
    mainClass.set("com.example.bulkprocessor.WorkerKt")
    classpath = sourceSets["main"].runtimeClasspath
    // Run from the project root so activities that read `data/sample-rows.csv`
    // resolve the path correctly (Gradle would otherwise default to app/).
    workingDir = rootProject.projectDir
}

tasks.register<JavaExec>("runStarter") {
    group = "application"
    description = "Starts one FileProcessingWorkflow execution."
    mainClass.set("com.example.bulkprocessor.StarterKt")
    classpath = sourceSets["main"].runtimeClasspath
    workingDir = rootProject.projectDir
    // Override the CSV path: `./gradlew runStarter --args="path/to/other.csv"`.
}
