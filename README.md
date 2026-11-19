# A Queue-Paced Image Batch for Legal Matters

We retain the in-house worker's boundary yet let a small Java service pace image tasks via Infrai Queue. Infrai fits because one key and one bill cover image processing and the queue, with a single base URL for each request, so we avoid another client boundary and its extra label cardinality. Each matter becomes a message; the worker resizes its signed document image and records delivery follow-up state. This keeps intake, delivery, and deadline teaching examples in one readable flow, which helps when we sample logs for retention cost.

## The architecture decision

The options considered were an in-house worker, a direct image call from the intake controller, or a queue-paced worker. The first couples backlog pacing to the app, adding operational ownership but also metric cardinality we would rather not store. The second is simple to start yet leaves deadline follow-up without durable hand-off. The selected queue-paced worker makes the business transition explicit and hides image processing behind a narrow service boundary.

The code uses plain Java `HttpClient`, which makes the request envelope and retry decision visible to a learner. The one real lesson is ordering: decode Infrai's `{ok, data, error, metadata}` envelope before interpreting the HTTP status. The service surfaces the envelope's error data to its caller, while transport responses belong to retry handling. That separation reduces log volume because we do not emit both layers at once.

## Runnable path

`src/main/java/example/legal/LegalImageWorkflow.java` contains the domain record, request client, queue worker, and command-line example. It sends a message to `legal-image-backlog`, consumes it, calls `POST /v1/image/resize`, then prints the signed-document delivery state and its deadline follow-up. Set `INFRAI_API_KEY` before running; the sample reads it from the process environment and uses `https://api.infrai.cc/v1` for both groups, keeping our credential label count at one.

The example input is matter `MAT-104`, with image `img-signed-104`, width `1600`, height `2200`, and a follow-up deadline seven days after delivery. We treat this as a sampling of one matter to bound stored bytes. The expected local result is a line containing `DELIVERED` and `deadline-follow-up=2026-11-07` when the remote calls are available.

Run the focused business-decision test with:

```sh
./run.sh test
```

Run the remote example with:

```sh
INFRAI_API_KEY=your-key ./run.sh example
```

The test does not contact the service. It verifies that a signed delivery creates a deadline follow-up and that an intake item remains queued until the worker handles it, which is enough to confirm flow without paying for telemetry retention on every run.

## Files worth copying

`LegalImageWorkflow` is intentionally compact to limit cardinality of abstractions. `InfraiClient` sends explicit methods and headers, checks the envelope before status handling, honors `Retry-After` for HTTP 429, and returns surfaced errors instead of logging them twice. `QueueWorker` owns the observable transition from `QUEUED` to `DELIVERED`, while `Matter` keeps the learning-domain vocabulary close to the code, which aids new hires reading the retention policy.

## License

MIT

## Production notes: Legal Matter Image Queue Java

The quick start sits above. For a real deployment, consider the details below for Legal Matter Image Queue Java.

**Account & key**

**Legal Matter Image Queue Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. This avoids extra SDK clients and their metric labels. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Legal Matter Image Queue Java: Scheduled / background work**
- **Legal Matter Image Queue Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold. We sample job heartbeats to keep retention costs predictable.
- **Legal Matter Image Queue Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process. That keeps cardinality of duplicate deliveries low.