# temporal-kotlin-starter

A minimal Kotlin application using the **Temporal Java SDK** directly (no Spring Boot, no Temporal Kotlin-specific SDK). Doubles as:

1. A working sample you can run to verify the Workflow + Activity wiring compiles.
2. A template you clone (via `bin/new-temporal-worker.sh`) to spin up new Temporal Kotlin samples.

## Structure

```
app/src/main/kotlin/com/example/temporalkotlinstarter/
├── GreetActivities.kt        # Activity interface
├── GreetActivitiesImpl.kt    # Activity implementation (the non-deterministic work)
├── GreetingWorkflow.kt       # Workflow interface
├── GreetingWorkflowImpl.kt   # Workflow implementation (deterministic orchestration)
├── GreetingWorker.kt         # Worker process — polls the task queue
└── Starter.kt                # Client — starts one workflow execution
bin/
└── new-temporal-worker.sh    # Scaffolds a new sample from this repo
```

## Running the built-in sample

Hand-authored to match:

```bash
gradle init --type kotlin-application \
    --dsl kotlin \
    --project-name temporal-kotlin-starter \
    --package com.example.temporalkotlinstarter \
    --test-framework kotlintest --java-version 21 --use-defaults
```

The Gradle wrapper binary isn't committed, so once (needs Gradle installed):

```bash
gradle wrapper --gradle-version 8.10 --distribution-type bin
```

Then, to run:

1. Start the local dev server (needs the [Temporal CLI](https://docs.temporal.io/cli)):
   ```bash
   temporal server start-dev
   ```
2. Worker:
   ```bash
   ./gradlew runWorker
   ```
3. Starter (new terminal):
   ```bash
   ./gradlew runStarter
   ```
   Expected: `Result: Hello, world!`

## Scaffolding a new sample from this template

```bash
bin/new-temporal-worker.sh my-new-sample
```

That creates `./my-new-sample/` as a copy of this repo with:

- `com.example.temporalkotlinstarter` → `com.example.mynewsample` (hyphens stripped, lowercased) in every `.kt`/`.kts`/`.md` file.
- The `app/src/{main,test}/kotlin/com/example/temporalkotlinstarter/` package directory renamed to match.
- `settings.gradle.kts`'s `rootProject.name` updated.
- A minimal README overwriting the meta-README you're reading now.
- `bin/` and sibling samples omitted (only the template files are copied).
- `gradle wrapper` run automatically (if `gradle` is on PATH), so `./gradlew` works immediately. Override the wrapper version with `GRADLE_VERSION=8.11 bin/new-temporal-worker.sh ...`.

Pass a second argument to override the target directory:

```bash
bin/new-temporal-worker.sh my-new-sample /tmp/scratch/my-new-sample
```

### Installing the scaffolder onto your PATH

Since the script resolves its own directory (following symlinks), you can drop a symlink anywhere on your PATH and it will still find this template repo:

```bash
ln -s "$PWD/bin/new-temporal-worker.sh" ~/bin/new-temporal-worker
new-temporal-worker my-new-sample
```

## Notes

- The Workflow/Activity split is deliberately preserved even for the trivial "Hello, world!" case — it's the piece of structure every other Temporal pattern (signals, queries, sagas, child workflows, retries) builds on. Deleting `GreetActivities*` and returning a string straight from the Workflow would "work" but teach the wrong mental model.
- The template uses `io.temporal:temporal-sdk:1.+` (floating minor). Pin to a specific version once you copy it into a real project.
