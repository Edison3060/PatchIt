#!/bin/sh
set -eu
: "${RESOLVE_TEST_BASE_URL:?local HTTPS base URL required}"
: "${RESOLVE_TEST_CA:?local test CA certificate required}"
: "${RESOLVE_TEST_DB_NAME:?disposable database name required}"
: "${RESOLVE_TEST_USERNAME:?tenant A scoped test account required}"
: "${RESOLVE_TEST_PASSWORD:?synthetic password required}"
: "${RESOLVE_TEST_TENANT_B_ASSET_ID:?tenant B synthetic asset UUID required}"
: "${RESOLVE_TEST_TENANT_B_TICKET_ID:?tenant B synthetic ticket UUID required}"
case "$RESOLVE_TEST_BASE_URL" in
  https://localhost:*|https://127.0.0.1:*) ;;
  *) echo "Refusing non-local or non-HTTPS target" >&2; exit 2 ;;
esac
case "$RESOLVE_TEST_DB_NAME" in
  resolve_test_*) ;;
  *) echo "Refusing non-disposable database" >&2; exit 2 ;;
esac
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
csrf="$(curl --fail --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" "$RESOLVE_TEST_BASE_URL/api/auth/csrf")"
printf '%s' "$csrf" > "$work/csrf.json"
header="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["headerName"])' "$work/csrf.json")"
token="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$work/csrf.json")"
login_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/login" -w '%{http_code}' -H "$header: $token" --data-urlencode "username=$RESOLVE_TEST_USERNAME" --data-urlencode "password=$RESOLVE_TEST_PASSWORD" "$RESOLVE_TEST_BASE_URL/api/auth/login")"
test "$login_status" = 204
asset_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/asset" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/assets/$RESOLVE_TEST_TENANT_B_ASSET_ID")"
ticket_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/ticket" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/tickets/$RESOLVE_TEST_TENANT_B_TICKET_ID")"
test "$asset_status" = 404
test "$ticket_status" = 404
printf 'Local two-tenant IDOR not-found response checks passed\n'
