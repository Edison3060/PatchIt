#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .build
javac --release 21 -d .build \
    backend/src/main/java/io/muzoo/ssc/resolve/domain/*.java \
    backend/src/main/java/io/muzoo/ssc/resolve/ingest/TaskParser.java \
    backend/src/test/java/io/muzoo/ssc/resolve/domain/*.java
java -ea -cp .build io.muzoo.ssc.resolve.domain.RemediationCoreTest contracts/fixtures
python3 scripts/check_contract_fixtures.py
sh scripts/test_session02.sh
