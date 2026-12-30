package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import static fr.cantale.plugin.discord.BotStore.duplicate;
import static fr.cantale.plugin.discord.BotStore.update;

/** Pari mutuel en Cantox. Un identifiant ne peut jamais être réutilisé. */
public final class EventBets {
    private EventBets() {}
    public static final List<String> TYPES = List.of("guerre", "pvp", "tournoi", "team");
    public static final String INVALID = "Nom de 1 à 32 caractères (lettres sans accent, chiffres, _ ou -).";
    private static final String UNAVAILABLE = "Pari introuvable ou déjà traité.";

    public static void initialize(Connection db) throws SQLException {
        try (var stmt = db.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS event_bets(
                      code VARCHAR(32) PRIMARY KEY, category VARCHAR(12) NOT NULL,
                      side_a VARCHAR(32) NOT NULL, side_b VARCHAR(32) NOT NULL, creator VARCHAR(36) NOT NULL,
                      closes_ms BIGINT NOT NULL, state VARCHAR(12) NOT NULL, revision BIGINT NOT NULL DEFAULT 0,
                      referee VARCHAR(36), settled_ms BIGINT)
                    """);
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS event_stakes(
                      code VARCHAR(32) NOT NULL, uuid VARCHAR(36) NOT NULL, side VARCHAR(32) NOT NULL,
                      stake INTEGER NOT NULL, payout BIGINT, PRIMARY KEY(code,uuid))
                    """);
        }
    }

    private record Market(String code, String category, String a, String b, String creator, long closes, String state) {
        String side(String label) {
            return a.equalsIgnoreCase(label) ? a : b.equalsIgnoreCase(label) ? b : null;
        }
    }

    private static Market market(java.sql.ResultSet row) throws SQLException {
        return new Market(row.getString("code"), row.getString("category"), row.getString("side_a"),
                row.getString("side_b"), row.getString("creator"), row.getLong("closes_ms"), row.getString("state"));
    }

    public static String create(Connection db, UUID admin, String code, String category,
                                String a, String b, int minutes) throws SQLException {
        if (!TYPES.contains(category) || minutes < 1 || minutes > 1440)
            return "Types possibles · guerre, pvp, tournoi, team. Durée de 1 à 1440 minutes.";
        for (String value : List.of(code, a, b)) if (!value.matches("[a-zA-Z0-9_-]{1,32}")) return INVALID;
        if (a.equalsIgnoreCase(b)) return "Les deux camps doivent être distincts.";
        try {
            update(db, """
                    INSERT INTO event_bets(code,category,side_a,side_b,creator,closes_ms,state)
                    VALUES(?,?,?,?,?,?,'OPEN')
                    """, code.toLowerCase(Locale.ROOT), category, a, b, admin.toString(), System.currentTimeMillis() + minutes * 60_000L);
            return "Pari ouvert · " + code + " · " + a + " contre " + b + " · " + minutes + " min.";
        } catch (SQLException e) {
            if (duplicate(e)) return "Identifiant déjà utilisé.";
            throw e;
        }
    }

    // Première opération de chaque transaction. Sérialise mises, verrouillage et paiement sur le même pari.
    private static Market lock(Connection db, String key) throws SQLException {
        if (update(db, "UPDATE event_bets SET revision=revision+1 WHERE code=? AND state IN ('OPEN','LOCKED')", key) != 1)
            return null;
        try (var stmt = db.prepareStatement("SELECT * FROM event_bets WHERE code=?")) {
            stmt.setString(1, key);
            try (var row = stmt.executeQuery()) { return row.next() ? market(row) : null; }
        }
    }

    public static String stake(Connection db, UUID player, String code, String choice, int amount) throws SQLException {
        if (amount < 1 || amount > 1000) return "Mise de 1 à 1 000 Cantox.";
        String key = code.toLowerCase(Locale.ROOT);
        return SqlTransaction.execute(db, () -> {
            Market m = lock(db, key);
            if (m == null || !m.state.equals("OPEN") || m.closes <= System.currentTimeMillis()) return "Mises fermées.";
            if (m.creator.equals(player.toString())) return "L’organisateur ne peut pas miser.";
            String side = m.side(choice);
            if (side == null) return "Choisis " + m.a + " ou " + m.b + ".";
            try (var stmt = db.prepareStatement("SELECT 1 FROM event_stakes WHERE code=? AND uuid=?")) {
                stmt.setString(1, key);
                stmt.setString(2, player.toString());
                try (var rows = stmt.executeQuery()) { if (rows.next()) return "Tu as déjà misé."; }
            }
            if (!PlayerBalanceRepository.applyDelta(db, player, -amount)) return "Solde insuffisant ou compte indisponible.";
            if (update(db, "INSERT INTO event_stakes(code,uuid,side,stake) VALUES(?,?,?,?)", key, player.toString(), side, amount) != 1)
                throw new SQLException("Mise non enregistrée");
            return "Mise enregistrée · " + amount + " Cantox sur " + side + " (" + key + ").";
        });
    }

    public static String close(Connection db, String code) throws SQLException {
        return update(db, "UPDATE event_bets SET state='LOCKED' WHERE code=? AND state='OPEN'", code.toLowerCase(Locale.ROOT)) == 1
                ? "Mises fermées pour " + code + "." : UNAVAILABLE;
    }

    private record Stake(UUID player, String side, long amount) {}

    /** Aucun frais. Les restes sont attribués aux plus fortes fractions puis par UUID. */
    public static String settle(Connection db, UUID admin, String code, String winner) throws SQLException {
        String key = code.toLowerCase(Locale.ROOT);
        return SqlTransaction.execute(db, () -> {
            Market m = lock(db, key);
            if (m == null) return UNAVAILABLE;
            long now = System.currentTimeMillis();
            if (winner != null && m.state.equals("OPEN") && m.closes > now) return "Ferme les mises avant le résultat.";
            String side = winner == null ? null : m.side(winner);
            if (winner != null && side == null) return "Camp inconnu.";
            List<Stake> bets = new ArrayList<>();
            try (var stmt = db.prepareStatement("SELECT uuid,side,stake FROM event_stakes WHERE code=? ORDER BY uuid")) {
                stmt.setString(1, key);
                try (var rows = stmt.executeQuery()) {
                    while (rows.next()) {
                        var id = UUID.fromString(rows.getString(1));
                        if (id.equals(admin)) return "Un parieur ne peut pas arbitrer son pari.";
                        bets.add(new Stake(id, rows.getString(2), rows.getLong(3)));
                    }
                }
            }
            long total = bets.stream().mapToLong(Stake::amount).sum();
            var wins = bets.stream().filter(s -> s.side.equals(side)).toList();
            long weight = wins.stream().mapToLong(Stake::amount).sum();
            var extra = new java.util.HashSet<UUID>();
            if (weight > 0) {
                long rest = total - wins.stream().mapToLong(s -> total * s.amount / weight).sum();
                wins.stream().sorted(Comparator.<Stake>comparingLong(s -> total * s.amount % weight).reversed()
                        .thenComparing(Stake::player)).limit(rest).forEach(s -> extra.add(s.player));
            }
            long paid = 0;
            for (Stake s : bets) {
                long payout = weight == 0 ? s.amount : !s.side.equals(side) ? 0
                        : total * s.amount / weight + (extra.contains(s.player) ? 1 : 0);
                if (payout > 0 && !PlayerBalanceRepository.applyDelta(db, s.player, payout))
                    throw new SQLException("Crédit impossible");
                if (update(db, "UPDATE event_stakes SET payout=? WHERE code=? AND uuid=? AND payout IS NULL",
                        payout, key, s.player.toString()) != 1) throw new SQLException("Versement incohérent");
                paid += payout;
            }
            String state = weight == 0 ? "REFUND" : side.equals(m.a) ? "A" : "B";
            if (paid != total || update(db, "UPDATE event_bets SET state=?,referee=?,settled_ms=? WHERE code=?",
                    state, admin.toString(), now, key) != 1) throw new SQLException("Total incohérent");
            return key + " · " + total + " Cantox " + (weight == 0 ? "remboursés." : "répartis. Victoire de " + side + ".");
        });
    }

    public static String list(Connection db, String code, UUID viewer) throws SQLException {
        boolean all = code == null;
        String where = all ? "WHERE state IN ('OPEN','LOCKED') ORDER BY closes_ms LIMIT 10" : "WHERE code=?";
        try (var stmt = db.prepareStatement("""
                SELECT b.*, (SELECT SUM(stake) FROM event_stakes WHERE code=b.code) AS pot,
                    (SELECT stake FROM event_stakes WHERE code=b.code AND uuid=?) AS mine,
                    (SELECT payout FROM event_stakes WHERE code=b.code AND uuid=?) AS paid
                FROM event_bets b
                """ + where)) {
            stmt.setString(1, viewer == null ? "" : viewer.toString());
            stmt.setString(2, viewer == null ? "" : viewer.toString());
            if (!all) stmt.setString(3, code.toLowerCase(Locale.ROOT));
            var text = new StringBuilder();
            try (var rows = stmt.executeQuery()) {
                while (rows.next()) {
                    Market m = market(rows);
                    long left = m.closes - System.currentTimeMillis();
                    String status = switch (m.state) {
                        case "A" -> "victoire de " + m.a;
                        case "B" -> "victoire de " + m.b;
                        case "REFUND" -> "remboursé";
                        default -> m.state.equals("LOCKED") || left <= 0 ? "fermé" : (left + 59999) / 60000 + " min";
                    };
                    if (!text.isEmpty()) text.append('\n');
                    text.append(m.code).append(" (").append(m.category).append(") · ").append(m.a).append(" vs ")
                            .append(m.b).append(" · ").append(rows.getLong("pot")).append(" Cantox · ").append(status);
                    if (rows.getInt("mine") > 0) text.append(" · mise ").append(rows.getInt("mine"));
                    if (rows.getObject("paid") != null) text.append(" · reçu ").append(rows.getLong("paid"));
                }
            }
            return text.isEmpty() ? "Aucun pari trouvé." : text.toString();
        }
    }
}
