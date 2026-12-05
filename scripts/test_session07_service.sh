#!/bin/sh
set -eu
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac --release 21 -d "$tmp" \
    $(find tests/isolation/session07 -name '*.java') \
    backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java \
    backend/src/main/java/io/muzoo/ssc/patchit/repository/ImportBatchRepository.java \
    backend/src/main/java/io/muzoo/ssc/patchit/repository/JdbcImportBatchRepository.java \
    backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java \
    tests/session07/ImportServiceSmoke.java tests/session07/JdbcImportSmoke.java
java -cp "$tmp" ImportServiceSmoke contracts/fixtures/session-07/valid-remediation.json
java -cp "$tmp" JdbcImportSmoke contracts/fixtures/session-07/valid-remediation.json
