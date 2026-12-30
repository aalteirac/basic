# Animal picture service

Fetches random cat, dog and bear pictures, stores them in a database and serves them
through a REST API and a small web page.

Java 21, Spring Boot, embedded H2 (encrypted), plain HTML/CSS/JS.

## Run with Docker

Needs Docker with Compose.

```bash
bash scripts/generate-secrets.sh      # once
docker compose up --build -d
open http://localhost:8080           # or just visit it in a browser
docker compose logs -f               # watch the logs
docker compose down                  # stop (add -v to also delete the pictures)
```

If port 8080 is taken: `APP_PORT=9090 docker compose up --build -d`.

## Run without Docker

Needs a Java 21 JDK. Maven and the database do not need to be installed; the first build downloads
Maven and the libraries, so it needs internet access.

```bash
bash scripts/generate-secrets.sh      # once
./mvnw verify                        # compile, test, package
java -jar target/picture-service.jar
```

The portable zip already contains `picture-service.jar`, so you can skip the build and run
`java -jar picture-service.jar`. Start it from the folder that contains `secrets/`.
Pictures are stored in `./data`. On Windows use `mvnw.cmd`, and run the scripts from Git Bash.

To use another port: `java -jar target/picture-service.jar --server.port=9090`.

## API

Fetch and save 1 to 10 pictures of a `cat`, `dog` or `bear`:

```bash
curl -X POST http://localhost:8080/api/pictures \
     -H 'Content-Type: application/json' \
     -d '{"animal":"dog","count":2}'
```

Returns `201` with the details of the saved pictures. If any download fails, nothing is saved.

Get the last stored picture of an animal:

```bash
curl -o dog.jpg http://localhost:8080/api/pictures/dog/latest
```

The file type depends on the image site; the `Content-Type` header tells you which it is.

| Status | Meaning |
| --- | --- |
| 400 | Bad input, such as an unknown animal or a count outside 1-10 |
| 404 | No picture of that animal is stored yet |
| 502 | An image site is down or returned something that is not an image |

Errors are JSON with a readable `detail` and a `requestId`:

```json
{"status": 404, "title": "Not Found", "detail": "No bear picture is stored yet. Fetch one first.",
 "instance": "/api/pictures/bear/latest", "requestId": "1f3a9c2e"}
```

## Image sites

| Animal | Site |
| --- | --- |
| Cat | `placecats.com` |
| Dog | `place.dog` |
| Bear | `placebear.com` |

## Tests

```bash
./mvnw verify              # automated tests; no internet or Docker needed
bash scripts/smoke-test.sh  # end-to-end check of a running app, using the real image sites
```

## CI/CD

GitHub Actions workflows are in `.github/workflows/`.

- **CI** (`ci.yml`) runs on every push to `main` and every pull request: tests, then a container
  start and smoke test.
- **Release** (`release.yml`) runs on version tags. It repeats CI, pushes an amd64 and arm64 image to
  `ghcr.io`, and creates a GitHub release with the portable zip.

```bash
git tag v1.0.0 && git push origin v1.0.0
```

## Troubleshooting

Every response has an `X-Request-Id` header. Search the log for it to see the whole request:

```
INFO [requestId=1f3a9c2e] ... upstream fetch animal=dog url=https://place.dog/412/305 outcome=success durationMs=231
INFO [requestId=1f3a9c2e] ... request method=POST path=/api/pictures status=201 durationMs=260
```

| Symptom | What to do |
| --- | --- |
| `The database password ... is missing` | Run `bash scripts/generate-secrets.sh` from the project folder. |
| `Cannot open the database` | Stop any other copy of the app. If `secrets/` was regenerated, restore the old files or delete the data. |
| `Port 8080 was already in use` | Use another port (see above). |
| `502` when fetching | The image site is failing. The error names the URL; try it in a browser. |

Health and metrics:

```bash
curl http://localhost:8080/actuator/health
curl http://localhost:8080/actuator/metrics/pictures.upstream.fetch    # count and time per download
curl http://localhost:8080/actuator/metrics/http.server.requests       # count and time per endpoint
```

## Passwords and security

- There are no default passwords and none are stored in the code, image or zip.
- `generate-secrets.sh` writes random passwords to `secrets/` (ignored by git). Keep them: the stored
  pictures cannot be read without them.
- Instead of files you can set `DB_PASSWORD` and `DB_FILE_PASSWORD`, for example from a secret manager.
  Files are preferred because environment variables are easier to leak.
- The database file is AES-encrypted and has no network port or web console.
- The container runs as a non-root user with a read-only filesystem.
- **The API has no authentication or TLS.** It only listens on your own machine. Add both before
  exposing it to a network.

## Project layout

```
src/main/java/com/example/pictures/
  api/         REST endpoints and error responses
  picture/     business logic and database access
  upstream/    downloading from the image sites
  config/      database setup, settings, startup errors
  telemetry/   request ids and request logging
src/main/resources/
  application.properties   all settings
  schema.sql               database table
  static/                  web page
```

A request goes `PictureController` → `PictureService` → `ImageClient` and `PictureRepository`.

To add an animal: add it to `Animal`, add its URL in `application.properties`, and add an option in
`static/index.html`.

`./mvnw package` also creates the portable zip in `dist/picture-service.zip`.
