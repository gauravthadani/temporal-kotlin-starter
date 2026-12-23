# worker-commands-sample

Kotlin sample using the Temporal Java SDK that shows activity cancellation delivered
through **worker commands**: the server pushes the cancel straight to the worker running
the activity, so the activity is cancelled without heartbeating. Generated from
`temporal-kotlin-starter`.

Requires Java SDK 1.42.0 or later (worker commands landed in
[temporalio/sdk-java#2917](https://github.com/temporalio/sdk-java/pull/2917)).

## Run

1. Start a local Temporal dev server with worker commands enabled (needs the
   [Temporal CLI](https://docs.temporal.io/cli)):
   ```bash
   temporal server start-dev \
     --dynamic-config-value frontend.WorkerCommandsEnabled=true \
     --dynamic-config-value system.enableCancelActivityWorkerCommand=true
   ```
2. In another terminal, start the worker:
   ```bash
   ./gradlew runWorker
   ```
3. In a third, start one workflow execution:
   ```bash
   ./gradlew runStarter
   ```
4. Within 20 seconds, cancel the workflow from the UI or with
   `temporal workflow cancel --workflow-id <id>`.

The history should show `ACTIVITY_TASK_CANCEL_REQUESTED`, then `ACTIVITY_TASK_STARTED` and
`ACTIVITY_TASK_CANCELED` about a second later, then `WORKFLOW_EXECUTION_CANCELED`:

```bash
temporal workflow show --workflow-id <id> -o json
```

## How the cancel reaches the activity

1. **Capability check.** At startup the SDK reads the namespace capability
   `workerCommands`. If it is false, none of the steps below happen and cancellation
   falls back to heartbeat responses.
2. **Per-worker command queue.** `WorkerFactory` starts a hidden Nexus worker
   (`WorkerCommandTaskHandler`) that polls
   `temporal-sys/worker-commands/<namespace>/<workerGroupingKey>`. Activity polls send
   this queue as `worker_control_task_queue`, so the server knows which worker owns each
   activity task.
3. **Server sends a command.** When the workflow cancels the activity
   (`ACTIVITY_TASK_CANCEL_REQUESTED`), the server sends an `ExecuteCommands` Nexus task
   with `cancel_activity{task_token}` to that worker's queue.
4. **Worker finds the activity.** On the command-poller thread:
   `WorkerCommandTaskHandler` → `requestCancelActivity(taskToken)` →
   `ActivityExecutionContextFactoryImpl.cleanupContext` →
   `HeartbeatContextImpl.cancelFromWorkerCommand()`. This stores an
   `ActivityCanceledException` and cancels the activity's `CancellationToken`, which runs
   every `onCancel` callback on that same thread.

The SDK never interrupts the activity thread. Cancellation is cooperative: the activity
only stops if its code notices the token.

## Writing the activity

`GreetActivitiesImpl.greet` connects the token to the coroutine running the work:

```kotlin
val ctx = Activity.getExecutionContext() // Thread-local: capture it before runBlocking.
return try {
    runBlocking {
        val job = coroutineContext.job
        ctx.cancellationToken.onCancel { job.cancel() }.use {
            delay(20.seconds)
            doWork(name)
        }
    }
} catch (e: CancellationException) {
    // Report it as a cancel only if Temporal requested one; otherwise let it fail normally.
    if (ctx.cancellationToken.isCancellationRequested) throw ActivityCanceledException(ctx.info, e)
    throw e
}
```

What happens on cancel:

| Step | Thread | What happens |
|---|---|---|
| `onCancel` lambda runs, calls `job.cancel()` | Command poller | Marks the job cancelled. Throws nothing. |
| `delay` throws `CancellationException` | Activity | `use` deregisters the callback; `runBlocking` rethrows. |
| `catch` throws `ActivityCanceledException` | Activity | The SDK sends `RespondActivityTaskCanceled`. |

Rules:

- **Connect the token to whatever the code waits on.** `job.cancel()` for coroutines,
  `future.cancel()` for async I/O, a latch for a plain wait. Without that connection the
  activity runs to completion.
- **Coroutine cancellation is cooperative too.** Suspending calls (`delay`, Ktor,
  channels) stop at their suspension point. CPU loops need `ensureActive()`. Blocking Java
  calls need `runInterruptible(Dispatchers.IO) { ... }`.
- **Throw exactly `io.temporal.client.ActivityCanceledException`.** It is the only
  exception the SDK reports as a cancel. A plain `CancellationException`, a wrapped
  exception or `CanceledFailure` is reported as a failure and retried.
- **Keep `onCancel` callbacks short and non-blocking.** They run on the command worker,
  which has only five slots.
- **Deregister the callback** (`use`/`close`) so a late cancel cannot affect a reused
  thread.

## Workflow side: cancellation type

`GreetingWorkflowImpl` uses `ActivityCancellationType.WAIT_CANCELLATION_COMPLETED`.

| Cancellation type | Does the workflow wait? | Effect in history |
|---|---|---|
| `TRY_CANCEL` (default) | No | `ACTIVITY_TASK_CANCEL_REQUESTED` and `WORKFLOW_EXECUTION_CANCELED` in the same workflow task. The activity is cancelled afterwards and its response is rejected, so it never appears. |
| `WAIT_CANCELLATION_COMPLETED` | Yes | `ACTIVITY_TASK_CANCELED` is recorded before the workflow closes. |
| `ABANDON` | No, and no cancel is sent | The activity runs to completion. |

## Troubleshooting

- **SDK logs are missing.** SLF4J falls back to the NOP logger without a backend, which
  hides `Activity canceled. ActivityId=...` and rejected-response warnings. Add a
  1.7-compatible backend such as `runtimeOnly("org.slf4j:slf4j-simple:1.7.36")`.
- **The cancel takes about 30 seconds or never arrives.** The namespace probably lacks
  the `workerCommands` capability. Check the dev-server flags above.
- **Heartbeats are still worth having for long activities.** They are no longer needed
  for cancellation, but a heartbeat timeout detects a crashed worker quickly and
  heartbeat details let a retry resume.
