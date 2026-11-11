#!/bin/sh
set -eu
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac --release 21 -d "$tmp" backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java tests/session07/TaskParserSmoke.java
java -cp "$tmp" TaskParserSmoke contracts/fixtures/session-07/valid-remediation.json
