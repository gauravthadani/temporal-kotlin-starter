plugins {
    kotlin("jvm") version "2.4.10"
    application
}

repositories {
    mavenCentral()
}

val temporalSdkVersion = "1.+"

dependencies {
    // Temporal Java SDK (used directly from Kotlin — no Kotlin-specific SDK needed)
    implementation("io.temporal:temporal-sdk:$temporalSdkVersion")

    // Loads client config (address, namespace, TLS, API key) from the default
    // Temporal profile — TOML config file or TEMPORAL_* env vars. Same code
    // path works for local dev and Temporal Cloud.
    implementation("io.temporal:temporal-envconfig:$temporalSdkVersion")

    // Kotlin standard test support
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    // Default `./gradlew run` target — points at the worker.
    // Use the dedicated runWorker / runStarter tasks below to be explicit.
    mainClass.set("com.example.temporalkotlinstarter.GreetingWorkerKt")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.register<JavaExec>("runWorker") {
    group = "application"
    description = "Starts the Temporal worker (long-running, polls the task queue)."
    mainClass.set("com.example.temporalkotlinstarter.GreetingWorkerKt")
    classpath = sourceSets["main"].runtimeClasspath
}

tasks.register<JavaExec>("runStarter") {
    group = "application"
    description = "Starts one execution of GreetingWorkflow and prints the result."
    mainClass.set("com.example.temporalkotlinstarter.StarterKt")
    classpath = sourceSets["main"].runtimeClasspath
}
