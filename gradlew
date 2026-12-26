#!/bin/bash
set -e

GRADLE_VERSION=8.9
GRADLE_DIR="$HOME/.gradle/manual"

mkdir -p "$GRADLE_DIR"

if [ ! -f "$GRADLE_DIR/gradle-$GRADLE_VERSION/bin/gradle" ]; then
    curl -L "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$GRADLE_DIR/gradle.zip"
    unzip -q "$GRADLE_DIR/gradle.zip" -d "$GRADLE_DIR"
fi

exec "$GRADLE_DIR/gradle-$GRADLE_VERSION/bin/gradle" "$@"
