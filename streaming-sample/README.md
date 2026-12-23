# streaming-sample

Kotlin sample using the Temporal Java SDK. Generated from
`temporal-kotlin-starter`.

## Run

1. Start a local Temporal dev server (needs the [Temporal CLI](https://docs.temporal.io/cli)):
   ```bash
   temporal server start-dev
   ```
2. In another terminal, start the worker:
   ```bash
   ./gradlew runWorker
   ```
3. In a third, kick off one workflow execution:
   ```bash
   ./gradlew runStarter
   ```
