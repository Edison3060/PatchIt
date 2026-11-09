#!/bin/sh
set -eu
: "${PATCHIT_TEST_BASE_URL:?local HTTPS base URL required}"
: "${PATCHIT_TEST_CA:?local test CA certificate required}"
: "${PATCHIT_TEST_DB_NAME:?disposable database name required}"
: "${PATCHIT_TEST_USERNAME:?tenant A scoped test account required}"
: "${PATCHIT_TEST_PASSWORD:?synthetic password required}"
: "${PATCHIT_TEST_TENANT_B_ASSET_ID:?tenant B synthetic asset UUID required}"
: "${PATCHIT_TEST_TENANT_B_TICKET_ID:?tenant B synthetic ticket UUID required}"
case "$PATCHIT_TEST_BASE_URL" in
  https://localhost:*|https://127.0.0.1:*) ;;
  *) echo "Refusing non-local or non-HTTPS target" >&2; exit 2 ;;
esac
case "$PATCHIT_TEST_DB_NAME" in
  patchit_test_*) ;;
  *) echo "Refusing non-disposable database" >&2; exit 2 ;;
esac
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
csrf="$(curl --fail --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" "$PATCHIT_TEST_BASE_URL/api/auth/csrf")"
printf '%s' "$csrf" > "$work/csrf.json"
header="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["headerName"])' "$work/csrf.json")"
token="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$work/csrf.json")"
login_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/login" -w '%{http_code}' -H "$header: $token" --data-urlencode "username=$PATCHIT_TEST_USERNAME" --data-urlencode "password=$PATCHIT_TEST_PASSWORD" "$PATCHIT_TEST_BASE_URL/api/auth/login")"
test "$login_status" = 204
asset_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/asset" -w '%{http_code}' "$PATCHIT_TEST_BASE_URL/api/assets/$PATCHIT_TEST_TENANT_B_ASSET_ID")"
ticket_status="$(curl --silent --show-error --cacert "$PATCHIT_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/ticket" -w '%{http_code}' "$PATCHIT_TEST_BASE_URL/api/tickets/$PATCHIT_TEST_TENANT_B_TICKET_ID")"
test "$asset_status" = 404
test "$ticket_status" = 404
printf 'Local two-tenant IDOR not-found response checks passed\n'
