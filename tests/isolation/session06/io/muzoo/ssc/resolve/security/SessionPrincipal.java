package io.muzoo.ssc.resolve.security;
import java.util.UUID;
public record SessionPrincipal(UUID principalId, UUID tenantId) {}
