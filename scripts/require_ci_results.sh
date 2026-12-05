#!/bin/sh
set -eu

if [ "$#" -ne 2 ] || [ "$1" != success ] || [ "$2" != success ]; then
    printf '%s\n' 'Phase gate requires successful build-and-test and security-scan jobs.' >&2
    exit 1
fi
