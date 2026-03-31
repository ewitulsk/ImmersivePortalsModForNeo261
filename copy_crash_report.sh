#!/bin/bash
CRASH_DIR=~/Documents/curseforge/minecraft/Instances/ImmersivePortals261/crash-reports
LATEST=$(ls -t "$CRASH_DIR"/*.txt 2>/dev/null | head -1)
if [ -n "$LATEST" ]; then
    cp "$LATEST" .
    echo "Copied $(basename "$LATEST")"
else
    echo "No crash reports found"
fi
