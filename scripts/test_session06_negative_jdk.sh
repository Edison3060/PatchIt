#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -d "$OUT" "$ROOT/backend/src/main/java/io/muzoo/ssc/patchit/security/SecurityBudget.java" "$ROOT/backend/src/main/java/io/muzoo/ssc/patchit/security/WindowLimiter.java" "$ROOT/backend/src/test/java/io/muzoo/ssc/patchit/security/SecurityNegativeSmoke.java"
java -cp "$OUT" io.muzoo.ssc.patchit.security.SecurityNegativeSmoke
