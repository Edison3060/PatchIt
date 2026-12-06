package io.muzoo.ssc.resolve.repository;

import io.muzoo.ssc.resolve.domain.Ticket.State;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

public record InventoryQuery(String search, UUID team, State state, Order order, String cursor) {
    public enum Order { ASC, DESC }

    public InventoryQuery {
        if (search != null && (search.length() > 120 || search.chars().anyMatch(Character::isISOControl))) {
            throw new IllegalArgumentException("Invalid search");
        }
        search = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        order = order == null ? Order.ASC : order;
        if (cursor != null && !cursor.matches("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}\\.[a-f0-9]{64}")) {
            throw new IllegalArgumentException("Invalid cursor");
        }
    }

    UUID position(String view, UUID tenant) {
        if (cursor == null) return null;
        UUID id = UUID.fromString(cursor.substring(0, 36));
        if (!cursor.equals(next(view, tenant, id))) throw new StaleCursor();
        return id;
    }

    String next(String view, UUID tenant, UUID id) {
        try {
            String key = String.join("|", view, tenant.toString(), id.toString(), order.name(),
                    String.valueOf(team), String.valueOf(state), search);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
            return id + "." + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }

    public static final class StaleCursor extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
