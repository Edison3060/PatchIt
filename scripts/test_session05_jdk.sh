#!/bin/sh
set -eu
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
javac -d "$tmp" backend/src/main/java/io/muzoo/ssc/resolve/security/LoginScope.java backend/src/main/java/io/muzoo/ssc/resolve/security/TenantRole.java backend/src/main/java/io/muzoo/ssc/resolve/security/TenantGuard.java backend/src/test/java/io/muzoo/ssc/resolve/security/LoginScopeSmoke.java backend/src/test/java/io/muzoo/ssc/resolve/security/TenantGuardSmoke.java
java -cp "$tmp" io.muzoo.ssc.resolve.security.LoginScopeSmoke
java -cp "$tmp" io.muzoo.ssc.resolve.security.TenantGuardSmoke
