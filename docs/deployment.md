# Container deployment baseline

## Scope

The repository builds a provider-neutral OCI image for the Spring Boot API. Cloud, region, managed PostgreSQL, secret manager, object storage, and queue vendors remain open decisions in the PRD; this document does not select them. The image is a packaging and staging baseline, not a production deployment by itself.

## Build and identify an image

Build and verify the application before creating the image:

```powershell
mvn --batch-mode --no-transfer-progress verify
docker build --tag orbisly/crm-api:<immutable-build-id> .
```

Use an immutable commit/build identifier and record the resulting image digest in the release record. Do not deploy `latest`. The build context excludes Git metadata, environment files, and all build output except the packaged application JAR.

## Runtime requirements

- Run the image as UID/GID `10001`; do not run as root.
- Provide database and future provider credentials through the deployment platform's secret manager. Never bake credentials into the image, build arguments, or checked-in manifests.
- Connect with a least-privilege `crm_app` database role. Keep schema migration credentials separate from API runtime credentials.
- Apply Flyway migrations as a controlled release step, then set `FLYWAY_ENABLED=false` on API instances. The default remains enabled for local development and tests. Do not give an API deployment a PostgreSQL superuser credential.
- Route traffic only after `/actuator/health/readiness` reports ready. Drain an instance before stopping it; keep at least two instances across failure zones when the chosen platform supports it.
- Set CPU/memory requests and limits from measured load tests; the JVM uses container memory awareness and exits on out-of-memory failure.
- Keep payment configuration at `mock` with `live-enabled=false`.

## Data and rollout limits

The current media adapter writes to local disk. A container filesystem is ephemeral, so this storage is for local/staging use only; production media requires the private object-storage adapter and restore/lifecycle controls before launch. Production also requires managed PostgreSQL encryption, TLS, point-in-time recovery, tested restores, a backup account isolated from application credentials, and a tested regional recovery runbook.

Use a rolling or canary rollout only after readiness, database compatibility, backward-compatible migrations, rollback behavior, and queue-worker coordination have been tested. The chosen cloud's infrastructure-as-code, network policy, WAF, secret manager, database, object storage, broker, alerting, and recovery resources must be implemented and reviewed after the hosting decision is made.

## Local image check

After building the JAR, run the image with disposable test credentials and a reachable PostgreSQL instance. Verify the container runs as UID `10001`, readiness becomes healthy, malformed/missing configuration fails safely, logs contain no credentials, and the API cannot write outside its configured media path. Do not use production records or real payment credentials in this check.
