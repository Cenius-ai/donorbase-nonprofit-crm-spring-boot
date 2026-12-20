#!/usr/bin/env bash
# Donorbase install: compiles the application and warms the Gradle dependency cache.
# Runs as an unprivileged user, installs only project-level dependencies, then exits.
# Every command is invoked directly with literal, quoted arguments — nothing is built by
# string interpolation, so no shell parsing happens on any value.
set -euo pipefail
cd "$(dirname "$0")"

export CI=true

echo "== Donorbase install =="

if ! command -v java > /dev/null 2>&1; then
  echo "Java is required. Install JDK 17 or newer first (see INSTALL.md)." >&2
  exit 1
fi

JAVA_VERSION="$(java -version 2>&1 | head -1)"
echo "Using ${JAVA_VERSION}"

echo "-> resolving dependencies and compiling (this is the slow step on a first run)"
if [ -f "./gradlew" ]; then
  sh "./gradlew" --no-daemon -q build -x test
else
  echo "Gradle wrapper missing, falling back to the system gradle."
  gradle --no-daemon -q build -x test
fi

echo "-> verifying the runnable artifact"
if [ ! -f "build/libs/donorbase.jar" ]; then
  echo "build/libs/donorbase.jar was not produced — the build failed." >&2
  exit 1
fi

cat <<'DONE'

Install complete. Nothing else is required: the database schema is created and the demo
data is seeded automatically the first time the server starts.

Start the app:
  sh ./gradlew bootRun          # development
  sh ./start.sh                 # packaged jar, honours the PORT environment variable (default 8080)

Demo login: cenius@cenius.ai / cenius
DONE
