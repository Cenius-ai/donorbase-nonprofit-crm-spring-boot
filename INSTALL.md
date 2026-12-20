# Installing Donorbase

Donorbase is a single Spring Boot application. "Installing" means fetching its Java
dependencies and compiling it — there is no database server to provision, no Node toolchain,
and no external service of any kind.

## 1. Prerequisites

| Requirement | Version | Notes |
| --- | --- | --- |
| JDK | 17 or newer | The app is compiled to Java 17 bytecode (`options.release = 17`). Gradle is supplied by the committed wrapper; no JDK is downloaded. |
| Disk | ~500 MB | Gradle cache plus the built jar. |
| Network | only during install | Maven Central is used to download dependencies. The app makes no outbound calls at runtime. |

Nothing else is required. The database (H2, file mode) is created on first boot.

## 2. Install (one command)

```bash
sh install.sh
```

This uses the Gradle wrapper (`sh ./gradlew`), resolves the dependency tree from Maven Central,
and compiles + packages the app (`build/libs/donorbase.jar`). It is safe to re-run and it exits
when it is done — it never starts the server.

The dependency manager for this project is **Gradle** — `build.gradle` plus the committed
wrapper in `gradle/wrapper/`. Do not add a `pom.xml`: Gradle is the only build in this repo.

## 3. Seed the demo data

Seeding is automatic and idempotent: the first time the application starts it creates the
schema, the demo user (`cenius@cenius.ai` / `cenius`, BCrypt-hashed) and the sample donors,
campaigns, gifts and pledges. Restarting never duplicates anything because every insert is
guarded by a check.

There is deliberately no separate seed command — a seed script that serves the app is the
classic way to end up with "port already in use" on the real launch.

## 4. Run

Development (uses the compiled classes, restarts cleanly):

```bash
sh ./gradlew bootRun
```

Packaged jar (build once, run many):

```bash
sh start.sh            # honours $PORT, defaults to 8080
```

Both bind `0.0.0.0`, so open <http://localhost:8080> from the host machine, or the container
address if you are running in one.

## 5. Test

```bash
sh ./gradlew test                # unit + MockMvc integration suite
bash scripts/smoke-test.sh       # optional: end-to-end HTTP checks against a running instance
```

## Configuration (optional)

Every setting has a working default, so a fresh clone boots with **no** environment variables
and **no** `.env` file. If you want to change something, export the variable (Spring Boot maps
`DONORBASE_ORGANISATION_NAME` to `donorbase.organisation.name`) or pass it to the JVM:

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port (the bind address is always `0.0.0.0`). |
| `SPRING_DATASOURCE_URL` | `jdbc:h2:file:./data/donorbase` | Point at another H2 file or an in-memory database. |
| `DONORBASE_ORGANISATION_NAME` | `Riverbend Community Foundation` | Organisation name on giving statements. |
| `DONORBASE_ORGANISATION_ADDRESS` | `214 Mill Street, Springfield, IL 62704` | Address block on statements. |
| `DONORBASE_ORGANISATION_TAX_ID` | `Tax identification available on request` | Tax line on statements. |

`.env.example` lists the same variables for reference. `.env` is ignored by Git — keep it that
way.

## Resetting the demo data

Stop the app and delete the database directory:

```bash
rm -rf data/
```

The next start recreates and reseeds everything.

## Troubleshooting

| Symptom | Cause and fix |
| --- | --- |
| `Unsupported class file major version` / `invalid target release` | Wrong JDK. The app targets Java 17: install JDK 17 or newer and check `java -version`. |
| `Address already in use` | Something else holds the port: `PORT=8081 sh start.sh`. |
| First start takes a minute | Gradle is resolving dependencies and compiling. `sh install.sh` does this ahead of time. |
| Empty pages after login | The `data/` directory was replaced by an empty database mid-run; stop the app, delete `data/` and restart to reseed. |
| Login says the password is incorrect | Email and password are exact. The seeded demo credential is `cenius@cenius.ai` / `cenius`; it is also printed on the login card. |

## Production notes

- The app is single-organisation and single-role by design (an MVP nonprofit deployment is one
  team). Put it behind your own reverse proxy and TLS; the session cookie is `HttpOnly` +
  `SameSite=Lax` and is intentionally *not* marked `Secure` so the same build works over plain
  HTTP on a laptop. Add `server.servlet.session.cookie.secure=true` behind HTTPS.
- Remove the demo user (`cenius@cenius.ai`) and the sample data before real use.
- Back up the `data/` directory — that is the whole database.
