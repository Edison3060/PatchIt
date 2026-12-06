#!/bin/sh
set -eu
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
base=backend/src/main/java/io/muzoo/ssc/resolve
compile() {
    if command -v javac >/dev/null; then
        javac --release 21 "$@"
    else
        java -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 "$@"
    fi
}
compile -d "$tmp" "$base/ingest/TaskParser.java" "$base/domain/ImportedFinding.java" \
    "$base/service/AssetMatchService.java" "$base/service/ImportPreviewService.java" \
    tests/session08/AssetMatchSmoke.java tests/session08/ImportPreviewSmoke.java
fixture=contracts/fixtures/session-07/valid-remediation.json
java -cp "$tmp" AssetMatchSmoke "$fixture"
java -cp "$tmp" ImportPreviewSmoke "$fixture"
