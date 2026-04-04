#!/bin/bash
# Build Immersive Portals for NeoForge 26.1 and copy the jar to this directory
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== Building Immersive Portals for NeoForge 26.1 ==="
./gradlew build --no-daemon 2>&1

# Find the built jar (excluding sources and javadoc jars)
JAR=$(find build/libs -name "*.jar" ! -name "*-sources.jar" ! -name "*-javadoc.jar" | head -1)

if [ -z "$JAR" ]; then
    echo "ERROR: No jar file found in build/libs/"
    exit 1
fi

# Copy to project root
cp "$JAR" "$SCRIPT_DIR/"
BASENAME=$(basename "$JAR")
echo "=== Build successful! Copied $BASENAME to $SCRIPT_DIR/ ==="
echo "Jar: $SCRIPT_DIR/$BASENAME"
