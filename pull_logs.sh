#!/bin/bash
# Pull crash logs and latest log from CurseForge instance into working directory
set -e

INSTANCE_DIR="$HOME/Documents/curseforge/minecraft/Instances/ImmersivePortals261"
DEST_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/instance_logs"

mkdir -p "$DEST_DIR"

# Copy crash reports
if [ -d "$INSTANCE_DIR/crash-reports" ]; then
    cp -v "$INSTANCE_DIR/crash-reports"/*.txt "$DEST_DIR/" 2>/dev/null || echo "No crash reports found"
fi

# Copy latest log
if [ -f "$INSTANCE_DIR/logs/latest.log" ]; then
    cp -v "$INSTANCE_DIR/logs/latest.log" "$DEST_DIR/"
    echo "Copied latest.log"
else
    echo "No latest.log found"
fi

# Copy debug log if exists
if [ -f "$INSTANCE_DIR/logs/debug.log" ]; then
    cp -v "$INSTANCE_DIR/logs/debug.log" "$DEST_DIR/"
    echo "Copied debug.log"
fi

echo "=== Logs copied to $DEST_DIR ==="
ls -la "$DEST_DIR/"
