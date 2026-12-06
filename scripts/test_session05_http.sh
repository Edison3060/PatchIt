#!/bin/sh
set -eu
: "${RESOLVE_TEST_BASE_URL:?local HTTPS base URL required}"
: "${RESOLVE_TEST_CA:?path to local test CA certificate required}"
: "${RESOLVE_TEST_USERNAME:?synthetic scoped login required}"
: "${RESOLVE_TEST_PASSWORD:?synthetic test password required}"
: "${RESOLVE_TEST_TENANT_ID:?synthetic tenant UUID required}"
case "$RESOLVE_TEST_BASE_URL" in
  https://localhost:*|https://127.0.0.1:*) ;;
  *) echo "Refusing non-local or non-HTTPS target" >&2; exit 2 ;;
esac
: "${RESOLVE_TEST_DB_NAME:?isolated database name required}"
case "$RESOLVE_TEST_DB_NAME" in
  resolve_test_*) ;;
  *) echo "Refusing non-disposable database" >&2; exit 2 ;;
esac
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
chmod 700 "$work"
csrf_response="$(curl --fail --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" "$RESOLVE_TEST_BASE_URL/api/auth/csrf")"
printf '%s' "$csrf_response" > "$work/csrf.json"
header="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["headerName"])' "$work/csrf.json")"
token="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["token"])' "$work/csrf.json")"
login_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/login" -w '%{http_code}' -H "$header: $token" --data-urlencode "username=$RESOLVE_TEST_USERNAME" --data-urlencode "password=$RESOLVE_TEST_PASSWORD" "$RESOLVE_TEST_BASE_URL/api/auth/login")"
test "$login_status" = 204
me_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/me.json" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/auth/me")"
test "$me_status" = 200
python3 - "$work/me.json" "$RESOLVE_TEST_TENANT_ID" <<'PY'
import json,sys
body=json.load(open(sys.argv[1]))
assert body['contractVersion']=='resolve-session/0'
assert body['tenantId']==sys.argv[2]
assert body['role'] in {'TEAM_MEMBER','ASSET_OWNER','VERIFIER','RISK_APPROVER','ADMINISTRATOR'}
assert 'passwordHash' not in body and 'password' not in body
PY
logout_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/logout" -w '%{http_code}' -H "$header: $token" -X POST "$RESOLVE_TEST_BASE_URL/api/auth/logout")"
test "$logout_status" = 204
post_logout_status="$(curl --silent --show-error --cacert "$RESOLVE_TEST_CA" -c "$work/cookie" -b "$work/cookie" -o "$work/after" -w '%{http_code}' "$RESOLVE_TEST_BASE_URL/api/auth/me")"
test "$post_logout_status" = 401
printf 'Local HTTPS login/me/logout/after-logout checks passed\n'
