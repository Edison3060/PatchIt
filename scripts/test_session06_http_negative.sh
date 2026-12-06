#!/bin/sh
set -eu
: "${RESOLVE_TEST_BASE_URL:?Required local HTTPS test base URL}"
: "${RESOLVE_TEST_DATABASE:?Required disposable test database name}"
: "${RESOLVE_TEST_CA:?Required CA certificate for local HTTPS}"
case "$RESOLVE_TEST_DATABASE" in resolve_test_*) ;; *) echo 'Refusing non-disposable database' >&2; exit 2;; esac
case "$RESOLVE_TEST_BASE_URL" in https://127.0.0.1:*|https://localhost:*) ;; *) echo 'Refusing non-loopback HTTPS target' >&2; exit 2;; esac
body=$(mktemp)
trap 'rm -f "$body"' EXIT
status=$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -o "$body" -w '%{http_code}' -X POST -H 'Content-Type: application/x-www-form-urlencoded' --data 'username=invalid&password=invalid' "$RESOLVE_TEST_BASE_URL/api/auth/login")
[ "$status" = '403' ] || { echo "Expected CSRF 403, got $status" >&2; exit 1; }
large=$(mktemp)
trap 'rm -f "$body" "$large"' EXIT
head -c 5000 /dev/zero | tr '\0' x > "$large"
status=$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -o "$body" -w '%{http_code}' -X POST -H 'Content-Type: application/x-www-form-urlencoded' --data-binary "@$large" "$RESOLVE_TEST_BASE_URL/api/auth/login")
[ "$status" = '413' ] || { echo "Expected size 413, got $status" >&2; exit 1; }
limited=0
i=0
while [ "$i" -lt 35 ]; do
  status=$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -o "$body" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/auth/csrf")
  [ "$status" = '429' ] && limited=1
  i=$((i + 1))
done
[ "$limited" -eq 1 ] || { echo 'Expected 429 during flood' >&2; exit 1; }
echo 'HTTP CSRF/413/429 checks PASS; manually verify DB no-mutation separately'
