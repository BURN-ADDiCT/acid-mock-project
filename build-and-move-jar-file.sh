#!/usr/bin/env bash
TARGET_DIR="/srv"
OWNER_USER="openlink"

# Ensure we are in the project root (where gradlew lives)
if [[ ! -f "gradlew" ]]; then
  echo "[ERROR] This script must be run from the project root (gradlew not found)." >&2
  exit 1
fi

./gradlew clean bootJar

# Locate the newest JAR
if ! ls build/libs/*.jar >/dev/null 2>&1; then
  echo "[ERROR] No JAR found in build/libs after build." >&2
  exit 1
fi
JAR_PATH=$(ls -t build/libs/*.jar | head -n 1)
JAR_FILE=$(basename "$JAR_PATH")

# requires super user privileges
if id -u "$OWNER_USER" >/dev/null 2>&1; then
  sudo chown "$OWNER_USER" "$JAR_PATH"
  echo "[INFO] Ownership set to $OWNER_USER for $JAR_PATH"
else
  echo "[WARN] User '$OWNER_USER' does not exist on this system. Skipping chown."
  exit 1
fi

if [[ ! -d "$TARGET_DIR" ]]; then
  echo "[INFO] Creating target directory: $TARGET_DIR"
  sudo mkdir -p "$TARGET_DIR"
fi

sudo cp -f "$JAR_PATH" "$TARGET_DIR/"
echo "[INFO] Copied $JAR_FILE to $TARGET_DIR/"