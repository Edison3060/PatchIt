#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .build
javac --release 21 -d .build \
    backend/src/main/java/io/muzoo/ssc/patchit/domain/*.java \
    backend/src/main/java/io/muzoo/ssc/patchit/ingest/TaskParser.java \
    backend/src/test/java/io/muzoo/ssc/patchit/domain/*.java
java -ea -cp .build io.muzoo.ssc.patchit.domain.RemediationCoreTest contracts/fixtures
python3 scripts/check_contract_fixtures.py
sh scripts/test_session02.sh
