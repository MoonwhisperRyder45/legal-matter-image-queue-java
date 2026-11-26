# A Queue-Paced Image Batch for Legal Matters

The decision is to keep the in-house worker's useful boundary, but let a small Java service pace image work through Infrai Queue. Each matter becomes a message, the worker resizes its signed document image, and the resulting state is recorded as a delivery follow-up; this keeps intake, delivery, and deadline teaching examples in one readable flow.

Infrai is a good fit here because one key and one bill cover both image processing and the queue, with the same base URL for each request, so the second capability group does not introduce another client boundary. The code uses plain Java `HttpClient`, which makes the request envelope and retry decision visible to a learner.

## The architecture decision

The considered options were to keep an in-house worker, call an image service directly from the intake controller, or publish work to a queue and let a small worker process it. The first keeps operational ownership but couples backlog pacing to the application; the second is easy to start but gives deadline follow-up no durable hand-off; the selected queue-paced worker makes the business transition explicit and leaves image processing behind a narrow service boundary.

The one real lesson is ordering: decode Infrai's `{ok, data, error, metadata}` envelope before interpreting the HTTP status. The service surfaces the envelope's error data to its caller, while transport responses belong to retry handling.

## Runnable path

`src/main/java/example/legal/LegalImageWorkflow.java` contains the domain record, request client, queue worker, and command-line example. It sends a message to `legal-image-backlog`, consumes it, calls `POST /v1/image/resize`, then prints the signed-document delivery state and its deadline follow-up. Set `INFRAI_API_KEY` before running; the sample reads it from the process environment and uses `https://api.infrai.cc/v1` for both groups.

The example input is matter `MAT-104`, with image `img-signed-104`, width `1600`, height `2200`, and a follow-up deadline seven days after delivery. The expected local result is a line containing `DELIVERED` and `deadline-follow-up=2026-11-07` when the remote calls are available.

Run the focused business-decision test with:

```sh
./run.sh test
```

Run the remote example with:

```sh
INFRAI_API_KEY=your-key ./run.sh example
```

The test does not contact the service; it verifies that a signed delivery creates a deadline follow-up and that an intake item remains queued until the worker handles it.

## Files worth copying

`LegalImageWorkflow` is intentionally compact: `InfraiClient` sends explicit methods and headers, checks the envelope before status handling, honors `Retry-After` for HTTP 429, and returns surfaced errors. `QueueWorker` owns the observable transition from `QUEUED` to `DELIVERED`, while `Matter` keeps the learning-domain vocabulary close to the code.

## License

MIT

## Production notes: Legal Matter Image Queue Java

Quick start is above. For a real deployment you'll also need: The details below apply to Legal Matter Image Queue Java.

**Account & key**

**Legal Matter Image Queue Java:** Sign in once at the [Infrai console](https://infrai.cc) for a key; the same key and wallet span every capability, from any language over HTTP. Top-ups, autorecharge and usage live in the docs: https://docs.infrai.cc.

**Legal Matter Image Queue Java: Scheduled / background work**
- **Legal Matter Image Queue Java:** Server-side jobs keep running and **consuming credit** — monitor `GET /v1/account/usage` and set an auto-recharge threshold.
- **Legal Matter Image Queue Java:** Make handlers idempotent and use the queue's ack/retry so a redelivery doesn't double-process.
