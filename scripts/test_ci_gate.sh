#!/bin/sh
set -eu

gate=scripts/require_ci_results.sh
sh "$gate" success success
for outcome in failure cancelled skipped; do
    if sh "$gate" "$outcome" success || sh "$gate" success "$outcome"; then
        printf 'Unexpected phase gate success for %s\n' "$outcome" >&2
        exit 1
    fi
done
if sh "$gate" success; then
    printf '%s\n' 'Unexpected phase gate success with missing result.' >&2
    exit 1
fi
printf '%s\n' 'Verified one pass and seven fail-closed outcomes.'
