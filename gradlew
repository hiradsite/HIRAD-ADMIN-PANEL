#!/usr/bin/env sh
set -eu
GRADLE_VERSION=9.3.0
BOOTSTRAP_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/hirad-bootstrap"
GRADLE_HOME="$BOOTSTRAP_DIR/gradle-$GRADLE_VERSION"
GRADLE_ZIP="$BOOTSTRAP_DIR/gradle-$GRADLE_VERSION-bin.zip"
if [ ! -x "$GRADLE_HOME/bin/gradle" ]; then
  mkdir -p "$BOOTSTRAP_DIR"
  echo "[HIRAD] Downloading Gradle $GRADLE_VERSION..."
  if command -v curl >/dev/null 2>&1; then
    curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$GRADLE_ZIP"
  else
    wget "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -O "$GRADLE_ZIP"
  fi
  unzip -q -o "$GRADLE_ZIP" -d "$BOOTSTRAP_DIR"
fi
exec "$GRADLE_HOME/bin/gradle" "$@"
