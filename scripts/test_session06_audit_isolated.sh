#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
SRC="$ROOT/tests/isolation/session06"
javac -d "$OUT" \
  "$SRC/io/muzoo/ssc/resolve/security/SessionPrincipal.java" \
  "$SRC/io/muzoo/ssc/resolve/repository/TenantScopedRepository.java" \
  "$SRC/org/springframework/jdbc/core/JdbcTemplate.java" \
  "$SRC/org/springframework/stereotype/Service.java" \
  "$SRC/org/springframework/transaction/annotation/Transactional.java" \
  "$ROOT/backend/src/main/java/io/muzoo/ssc/resolve/repository/AuditService.java" \
  "$SRC/io/muzoo/ssc/resolve/repository/AuditIsolatedSmoke.java"
java -cp "$OUT" io.muzoo.ssc.resolve.repository.AuditIsolatedSmoke
