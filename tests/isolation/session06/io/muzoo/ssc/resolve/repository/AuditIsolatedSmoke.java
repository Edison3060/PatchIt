package io.muzoo.ssc.resolve.repository;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
public final class AuditIsolatedSmoke {
    private static int checks;
    private static void yes(boolean condition) {
        if (!condition) throw new AssertionError("audit check " + checks);
        checks++;
    }
    private static void fails(Runnable run) {
        try { run.run(); } catch (IllegalArgumentException | IllegalStateException expected) { checks++; return; }
        throw new AssertionError("exception missing");
    }
    public static void main(String[] args) {
        UUID principal = UUID.randomUUID(), tenant = UUID.randomUUID(), ticket = UUID.randomUUID();
        TenantScopedRepository repo = new TenantScopedRepository();
        JdbcTemplate jdbc = new JdbcTemplate();
        AuditService service = new AuditService(repo, jdbc);
        SessionPrincipal actor = new SessionPrincipal(principal, tenant);
        repo.changed = 1;
        yes(service.startTicketInternal(actor, ticket));
        yes(repo.calls == 1 && jdbc.calls == 1);
        yes(jdbc.sql.contains("INSERT INTO resolve.audit_events"));
        yes(jdbc.sql.contains("TICKET_STATE_CHANGED"));
        yes(jdbc.args.length == 4 && jdbc.args[0].equals(tenant));
        yes(jdbc.args[2].equals(principal) && jdbc.args[3].equals(ticket));
        repo.changed = 0;
        yes(!service.startTicketInternal(actor, ticket));
        yes(jdbc.calls == 1);
        repo.changed = 2;
        fails(() -> service.startTicketInternal(actor, ticket));
        yes(jdbc.calls == 1);
        repo.changed = 1;
        jdbc.result = 0;
        fails(() -> service.startTicketInternal(actor, ticket));
        fails(() -> service.startTicketInternal(actor, null));
        System.out.println("AuditIsolatedSmoke " + checks + " stubbed-method checks PASS; transaction/DB NOT verified");
    }
}
