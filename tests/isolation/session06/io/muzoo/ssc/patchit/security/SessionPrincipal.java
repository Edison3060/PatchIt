package io.muzoo.ssc.patchit.security;
import java.util.UUID;
public record SessionPrincipal(UUID principalId, UUID tenantId) {}
