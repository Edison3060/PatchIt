package io.muzoo.ssc.resolve.security;

public final class LoginScopeSmoke {
    public static void main(String[] args) {
        LoginScope valid = LoginScope.parse("tenant-a/operator_1");
        if (!valid.tenantKey().equals("tenant-a") || !valid.loginName().equals("operator_1")) {
            throw new AssertionError("valid login parsed incorrectly");
        }
        String[] negatives = {"tenant-a", "/operator", "tenant/", "tenant/operator/extra", "../operator", "t/with space", "t//operator", "t/op:admin", "t/ü"};
        for (String invalid : negatives) {
            try {
                LoginScope.parse(invalid);
                throw new AssertionError("Unexpectedly accepted " + invalid);
            } catch (IllegalArgumentException expected) {
            }
        }
        System.out.println("LoginScope: 1 valid and " + negatives.length + " invalid cases passed");
    }
}
