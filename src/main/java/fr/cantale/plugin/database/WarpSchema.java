package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;

public final class WarpSchema {
    private WarpSchema() {}

    public static void migrate(Connection db) throws SQLException {
        try (var stmt = db.createStatement()) {
            try (var rows = stmt.executeQuery("SELECT * FROM warps WHERE 1=0")) {
                var fields = rows.getMetaData();
                for (int i = 1; i <= fields.getColumnCount(); i++)
                    if ("pvp_radius".equalsIgnoreCase(fields.getColumnName(i))) return;
            }
            try {
                stmt.executeUpdate("ALTER TABLE warps ADD COLUMN pvp_radius INTEGER NOT NULL DEFAULT 0");
            } catch (SQLException e) {
                // Une seconde instance peut avoir ajouté la colonne entre les deux requêtes.
                if (e.getErrorCode() != 1060) throw e;
            }
        }
    }
}
