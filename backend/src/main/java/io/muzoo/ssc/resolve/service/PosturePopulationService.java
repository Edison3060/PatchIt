package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiFunction;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public final class PosturePopulationService {
    private static final System.Logger LOG = System.getLogger(PosturePopulationService.class.getName());
    private static final String POPULATION_SQL = sql("population.sql");

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    private final ActiveMembership memberships;
    private final TransactionTemplate transaction;

    public PosturePopulationService(JdbcTemplate jdbc, ActiveMembership memberships,
            PlatformTransactionManager manager) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
        this.memberships = memberships;
        this.transaction = new TransactionTemplate(manager);
        transaction.setReadOnly(true);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public PosturePopulation measure(SessionPrincipal actor, PosturePopulation.Window window) {
        return read(actor, window, (parameters, observedAt) -> named.queryForObject(POPULATION_SQL
                + "SELECT * FROM asset_population CROSS JOIN ticket_population", parameters,
                (row, index) -> population(row, actor.tenantId(), window, observedAt)));
    }

    <T> T read(SessionPrincipal actor, PosturePopulation.Window window,
            BiFunction<MapSqlParameterSource, Instant, T> report) {
        if (actor == null || actor.role() != TenantRole.ADMINISTRATOR) {
            throw denied();
        }
        Objects.requireNonNull(window, "window");
        return Objects.requireNonNull(transaction.execute(transactionStatus -> {
            try {
                memberships.verify(actor);
            } catch (ResponseStatusException unavailable) {
                throw denied();
            }
            Instant observedAt = Objects.requireNonNull(
                    jdbc.queryForObject("SELECT transaction_timestamp()", OffsetDateTime.class)).toInstant();
            if (observedAt.isBefore(window.end())) {
                LOG.log(System.Logger.Level.DEBUG, "POSTURE_PERIOD_NOT_CLOSED");
                throw new IllegalArgumentException("Posture period has not ended");
            }
            var parameters = new MapSqlParameterSource("tenant", actor.tenantId())
                    .addValue("start", window.start().atOffset(ZoneOffset.UTC))
                    .addValue("cutoff", window.end().atOffset(ZoneOffset.UTC));
            return report.apply(parameters, observedAt);
        }));
    }

    static PosturePopulation population(ResultSet row, UUID tenantId, PosturePopulation.Window window,
            Instant observedAt) throws SQLException {
        return new PosturePopulation(tenantId, window, observedAt, row.getLong("asset_population"),
                row.getLong("ticket_population"), row.getLong("excluded_unenrolled_assets"),
                row.getLong("excluded_retired_assets"), row.getLong("excluded_unbound_tickets"),
                row.getLong("excluded_asset_tickets"));
    }

    static String sql(String name) {
        try (var input = new ClassPathResource("posture/" + name).getInputStream()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8) + "\n";
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static SecurityException denied() {
        LOG.log(System.Logger.Level.DEBUG, "POSTURE_SCOPE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }
}
