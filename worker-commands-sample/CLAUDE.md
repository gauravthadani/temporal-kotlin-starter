# worker-commands-sample

Sample for activity cancellation through Temporal worker commands (Java SDK 1.42.0, Kotlin).
The design, the SDK internals involved and the rules for cancellable activities are in the README.

@README.md

Notes for working on this project:
- The SDK source is at `~/Work/Code/src/github.com/temporalio/sdk-java`. Worker commands are
  implemented in `internal/worker/WorkerCommandTaskHandler.java` and
  `internal/activity/HeartbeatContextImpl.java` (`cancelFromWorkerCommand`).
- Inspect a run with `temporal workflow show --workflow-id <id> -o json`.
