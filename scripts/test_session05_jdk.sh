#!/bin/sh
set -eu
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" backend/src/main/java/io/muzoo/ssc/patchit/security/LoginScope.java backend/src/main/java/io/muzoo/ssc/patchit/security/TenantRole.java backend/src/test/java/io/muzoo/ssc/patchit/security/LoginScopeSmoke.java
java -cp "$tmp" io.muzoo.ssc.patchit.security.LoginScopeSmoke
