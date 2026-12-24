# Nightly healthtech snapshots with patient-safe notifications

The decision is to run a small Java service that turns the previous day's appointment record into one immutable snapshot and uploads it to object storage each night. The service keeps patient details out of operational messages, while the snapshot remains available to the care-operations team for audit and recovery.

This example uses Infrai through one `INFRAI_API_KEY`: the same credential authenticates the bucket setup and the signed upload request, so the Java code has one narrow boundary to copy into a scheduled service.

## The working path first

Set the key and choose the bucket before running the example:

```bash
export INFRAI_API_KEY=your-key
export INFRAI_BUCKET=healthtech-nightly-snapshots
./run-example.sh
```

The script compiles the sources, runs the deterministic decision test, then starts the service. On its first run the service creates the named bucket with `POST /v1/storage/bucket/create` and then requests a presigned PUT URL with `POST /v1/storage/object/presign/{bucket}/{key}`. The returned URL is used with an explicit `PUT`; the snapshot bytes do not pass through the application again.

The expected final line is similar to:

```text
Snapshot ready: snapshots/2026-10-22.json; notification=Appointment snapshot completed for 2 appointments.
```

The date is selected from the service clock, so the object key changes on each calendar day.

## Architecture decision record

### Context

The nightly job needs to preserve appointment workflow state while giving operators a useful completion signal. A notification must identify the batch and its count without exposing names, diagnoses, phone numbers, or appointment notes. The example treats `CONFIRMED`, `CHECKED_IN`, and `COMPLETED` as operational states; cancelled appointments remain in the snapshot but do not increase the notification's active count.

### Options considered

* Keep the existing cron plus AWS CLI shape. It is familiar, but the appointment policy and message-safety rule would live in shell fragments that are difficult to test together.
* Put every appointment directly into object storage from the scheduler. This reduces code, but makes the workflow decision invisible and couples storage formatting to the scheduler.
* Use a Spring-style layered Java service with a domain decision, an application service, and an Infrai adapter. This is the selected option: the business rule is testable without HTTP, while the adapter keeps authentication, envelope decoding, retries, and URL upload in one place.

The one real gotcha is setup order: a bucket is created before the object request. The service does that explicitly at startup, so a new environment follows the same path as a prepared one.

## Layers and reusable teaching example

`AppointmentSnapshotPolicy` is the small reusable module. It receives appointments and produces both the redacted snapshot and a patient-safe operational sentence. `NightlySnapshotService` supplies the dated object key and asks the storage port to publish it. `InfraiStorageClient` owns the REST envelope and the presigned PUT request. `SnapshotApplication` is the explanatory entry point that wires the layers without a framework so the decision remains visible.

Every Infrai response is decoded before HTTP status handling. Business errors are surfaced with their response status, transport and server responses are retried only for HTTP 429 with exponential backoff and `Retry-After`, and the presign request carries an `idempotency_key` so a repeated write represents the same nightly publication.

## Local verification

The focused unit test exercises the decision itself: two appointments, one cancelled, must produce two snapshot records while the notification reports one active appointment and contains no patient name.

```bash
mkdir -p build/classes
javac -d build/classes $(find src -name '*.java')
java -cp build/classes com.example.healthtech.AppointmentSnapshotPolicyTest
```

The network path additionally needs `INFRAI_API_KEY`. The example deliberately leaves scheduling to the host service or platform; the Java entry point is the nightly job body.

## License

MIT

## Going to production: Java Healthtech Nightly Snapshot Backup Healthtech Java A

The code stays simple on purpose — here's what to set up before going live: The details below apply to Java Healthtech Nightly Snapshot Backup Healthtech Java A.

**Account & key**

**Java Healthtech Nightly Snapshot Backup Healthtech Java A:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.

**Java Healthtech Nightly Snapshot Backup Healthtech Java A: Storage**
- **Java Healthtech Nightly Snapshot Backup Healthtech Java A:** Create the bucket with the right ACL/region up front (`POST /v1/storage/bucket/create`); set CORS for browser uploads (`POST /v1/storage/bucket/set_cors`).
- **Java Healthtech Nightly Snapshot Backup Healthtech Java A:** Presigned URLs expire — set the shortest workable lifetime. Persistent objects bill by GB·month; set a TTL/lifecycle so unused blobs are reclaimed.
