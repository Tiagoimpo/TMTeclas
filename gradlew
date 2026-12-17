#!/usr/bin/env sh
set -eu

APP_HOME="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
GRADLE_VERSION_DEFAULT="8.9"
DIST_ZIP="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION_DEFAULT}-bin/gradle-${GRADLE_VERSION_DEFAULT}-bin.zip"
DIST_DIR="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION_DEFAULT}-bin"

if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi

if [ ! -d "$DIST_DIR" ]; then
  mkdir -p "$DIST_DIR"
  curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION_DEFAULT}-bin.zip" -o "$DIST_ZIP"
  unzip -qo "$DIST_ZIP" -d "$DIST_DIR"
fi

GRADLE_BIN="$(find "$DIST_DIR" -maxdepth 3 -type f -name gradle | head -n 1)"
exec "$GRADLE_BIN" "$@"
