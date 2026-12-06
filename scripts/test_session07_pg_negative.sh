#!/bin/sh
set -eu
if [ "${RESOLVE_ALLOW_DISPOSABLE_DB:-}" != YES ]; then
    printf '%s\n' 'Refusing database test: RESOLVE_ALLOW_DISPOSABLE_DB=YES required' >&2
    exit 2
fi
case "${RESOLVE_TEST_DB:-}" in
    resolve_test_*) ;;
    *) printf '%s\n' 'Refusing database test: disposable resolve_test_* database name required' >&2; exit 2 ;;
esac
case "${PGHOST:-127.0.0.1}" in
    127.0.0.1|localhost) ;;
    *) printf '%s\n' 'Refusing non-loopback PostgreSQL host' >&2; exit 2 ;;
esac
command -v psql >/dev/null || { printf '%s\n' 'psql unavailable' >&2; exit 2; }
psql -X -v ON_ERROR_STOP=1 --dbname="$RESOLVE_TEST_DB" --file=tests/sql/session07_import_negative.sql
