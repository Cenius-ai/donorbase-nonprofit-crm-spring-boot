#!/usr/bin/env bash
# Donorbase launcher: runs the packaged jar in the foreground on 0.0.0.0, port from the PORT env var.
# Builds the jar first if it is missing (e.g. on a warm container where install was skipped).
set -euo pipefail
cd "$(dirname "$0")"

PORT="${PORT:-8080}"
export PORT

if [ ! -f build/libs/donorbase.jar ]; then
  echo "Building build/libs/donorbase.jar ..."
  if [ -f "$(pwd)/gradlew" ]; then
    sh ./gradlew --no-daemon -q bootJar
  else
    gradle --no-daemon -q bootJar
  fi
fi

echo "Donorbase listening on 0.0.0.0:${PORT}"
exec java -jar build/libs/donorbase.jar
