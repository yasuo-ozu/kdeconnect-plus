#!/usr/bin/env bash
# Run instrumented tests on an Android emulator.
# Used by CI and locally. Assumes: Android SDK, Gradle, KVM available.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$SCRIPT_DIR/../android"

cd "$PROJECT_DIR"

echo "==> Running unit tests (JVM)"
./gradlew test --no-daemon --stacktrace

echo "==> Running instrumented tests (emulator)"
./gradlew connectedAndroidTest --no-daemon --stacktrace

echo "==> All tests passed"
