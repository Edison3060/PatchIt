#!/bin/sh
set -eu
: "${RESOLVE_TEST_BASE_URL:?local HTTPS base URL required}"
: "${RESOLVE_TEST_CA:?local test CA certificate required}"
: "${RESOLVE_TEST_DB_NAME:?disposable database name required}"
: "${RESOLVE_TEST_USERNAME:?synthetic login required}"
case "$RESOLVE_TEST_BASE_URL" in
  https://localhost:*|https://127.0.0.1:*) ;;
  *) echo "Refusing non-local or non-HTTPS target" >&2; exit 2 ;;
esac
case "$RESOLVE_TEST_DB_NAME" in
  resolve_test_*) ;;
  *) echo "Refusing non-test database" >&2; exit 2 ;;
esac
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
csrf="$(curl --fail --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" "$RESOLVE_TEST_BASE_URL/api/auth/csrf")"
printf '%s' "$csrf" > "$work/csrf.json"
header="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["headerName"])' "$work/csrf.json")"
token="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$work/csrf.json")"
wrong_password_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/bad-login" -w '%{http_code}' -H "$header: $token" --data-urlencode "username=$RESOLVE_TEST_USERNAME" --data-urlencode 'password=deliberately-wrong-for-negative-test' "$RESOLVE_TEST_BASE_URL/api/auth/login")"
test "$wrong_password_status" = 401
fake_cookie_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -H 'Cookie: JSESSIONID=not-a-real-session' -o "$work/fake-cookie" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/auth/me")"
test "$fake_cookie_status" = 401
anonymous_write_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -o "$work/anonymous-write" -w '%{http_code}' -X PATCH -H 'Content-Type: application/json' -d '{"state":"RESOLVED"}' "$RESOLVE_TEST_BASE_URL/api/tickets/11111111-1111-4111-8111-111111111111")"
case "$anonymous_write_status" in
  401|403) ;;
  *) echo "Anonymous mutation not denied" >&2; exit 1 ;;
esac
printf 'Local negative login, fake cookie and anonymous mutation checks passed\n'
