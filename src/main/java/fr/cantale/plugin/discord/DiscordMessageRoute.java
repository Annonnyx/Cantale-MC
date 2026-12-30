package fr.cantale.plugin.discord;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;

public record DiscordMessageRoute(Kind kind, String recipient, String message) {
    public enum Kind { PUBLIC, PRIVATE, REPLY, HELP }

    public static DiscordMessageRoute parse(String[] args) {
        if (args.length >= 2 && "public".equalsIgnoreCase(args[0])) {
            return new DiscordMessageRoute(Kind.PUBLIC, "", String.join(" ", Arrays.copyOfRange(args, 1, args.length)));
        }
        if (args.length >= 3) {
            Kind kind = switch (args[0].toLowerCase(Locale.ROOT)) {
                case "mp", "pm", "msg" -> Kind.PRIVATE;
                case "reply" -> Kind.REPLY;
                default -> Kind.HELP;
            };
            if (kind != Kind.HELP) {
                return new DiscordMessageRoute(kind, args[1], String.join(" ", Arrays.copyOfRange(args, 2, args.length)));
            }
        }
        return new DiscordMessageRoute(Kind.HELP, "", "");
    }

    public static String uniqueRecipient(Connection conn, String name) throws SQLException {
        if (conn == null) throw new SQLException("Connexion indisponible");
        boolean handle = name.startsWith("@");
        String sql = handle ? "SELECT discord_id FROM discord_links WHERE LOWER(discord_username)=LOWER(?)"
                : """
                SELECT DISTINCT d.discord_id FROM discord_links d LEFT JOIN players p ON p.uuid=d.uuid
                WHERE LOWER(p.username)=LOWER(?) OR LOWER(d.discord_username)=LOWER(?)
                  OR LOWER(d.discord_display_name)=LOWER(?)
                """;
        try (var stmt = conn.prepareStatement(sql + " LIMIT 2")) {
            for (int i = 1; i <= (handle ? 1 : 3); i++) stmt.setString(i, handle ? name.substring(1) : name);
            try (var rs = stmt.executeQuery()) {
                if (!rs.next()) return null;
                String id = rs.getString(1);
                return rs.next() ? null : id;
            }
        }
    }
}
