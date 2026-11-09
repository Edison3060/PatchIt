package io.muzoo.ssc.patchit.security;

public record LoginScope(String tenantKey, String loginName) {
    public static LoginScope parse(String input) {
        if (input == null || input.length() > 130) {
            throw new IllegalArgumentException("Invalid account identifier");
        }
        int slash = input.indexOf('/');
        if (slash < 1 || slash != input.lastIndexOf('/') || slash == input.length() - 1) {
            throw new IllegalArgumentException("Invalid account identifier");
        }
        String tenant = input.substring(0, slash);
        String login = input.substring(slash + 1);
        if (!tenant.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}")
                || !login.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}")) {
            throw new IllegalArgumentException("Invalid account identifier");
        }
        return new LoginScope(tenant, login);
    }
}
