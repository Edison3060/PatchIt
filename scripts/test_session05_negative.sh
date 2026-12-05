#!/bin/sh
set -eu
: "${PATCHIT_TEST_BASE_URL:?local HTTPS base URL required}"
: "${PATCHIT_TEST_CA:?local test CA certificate required}"
: "${PATCHIT_TEST_DB_NAME:?disposable database name required}"
: "${PATCHIT_TEST_USERNAME:?synthetic login required}"
case "$PATCHIT_TEST_BASE_URL" in
  https://localhost:*|https://127.0.0.1:*) ;;
  *) echo "Refusing non-local or non-HTTPS target" >&2; exit 2 ;;
esac
case "$PATCHIT_TEST_DB_NAME" in
  patchit_test_*) ;;
  *) echo "Refusing non-test database" >&2; exit 2 ;;
esac
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
csrf="$(curl --fail --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" "$PATCHIT_TEST_BASE_URL/api/auth/csrf")"
printf '%s' "$csrf" > "$work/csrf.json"
header="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["headerName"])' "$work/csrf.json")"
token="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$work/csrf.json")"
wrong_password_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/bad-login" -w '%{http_code}' -H "$header: $token" --data-urlencode "username=$PATCHIT_TEST_USERNAME" --data-urlencode 'password=deliberately-wrong-for-negative-test' "$PATCHIT_TEST_BASE_URL/api/auth/login")"
test "$wrong_password_status" = 401
fake_cookie_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -H 'Cookie: JSESSIONID=not-a-real-session' -o "$work/fake-cookie" -w '%{http_code}' "$PATCHIT_TEST_BASE_URL/api/auth/me")"
test "$fake_cookie_status" = 401
anonymous_write_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -o "$work/anonymous-write" -w '%{http_code}' -X PATCH -H 'Content-Type: application/json' -d '{"state":"RESOLVED"}' "$PATCHIT_TEST_BASE_URL/api/tickets/11111111-1111-4111-8111-111111111111")"
case "$anonymous_write_status" in
  401|403) ;;
  *) echo "Anonymous mutation not denied" >&2; exit 1 ;;
esac
printf 'Local negative login, fake cookie and anonymous mutation checks passed\n'
