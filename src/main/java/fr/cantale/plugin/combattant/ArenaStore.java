package fr.cantale.plugin.combattant;

import com.google.gson.Gson;
import java.sql.*;
import java.util.*;

final class ArenaStore {
    private static final Gson JSON = new Gson();
    private ArenaStore() {}

    static Map<String,Arena> load(Connection db) throws SQLException {
        var result = new TreeMap<String,Arena>(String.CASE_INSENSITIVE_ORDER);
        try (var s = db.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS combat_arenas (name VARCHAR(32) PRIMARY KEY, definition LONGTEXT NOT NULL)");
            try (var rows = s.executeQuery("SELECT name,definition FROM combat_arenas")) {
                while (rows.next()) {
                    var arena = JSON.fromJson(rows.getString(2), Arena.class);
                    if (!arena.name().equals(rows.getString(1)) || result.values().stream().anyMatch(arena::overlaps))
                        throw new SQLException("Arène incohérente");
                    result.put(arena.name(),arena);
                }
            }
        }
        return result;
    }

    static boolean save(Connection db,Arena arena,boolean create) throws SQLException {
        String sql = create ? "INSERT INTO combat_arenas(definition,name) VALUES(?,?)"
                : "UPDATE combat_arenas SET definition=? WHERE name=?";
        try (var ps = db.prepareStatement(sql)) {
            ps.setString(1,JSON.toJson(arena));
            ps.setString(2,arena.name());
            return ps.executeUpdate()==1;
        }
    }

    static boolean remove(Connection db,String name) throws SQLException {
        try (var ps = db.prepareStatement("DELETE FROM combat_arenas WHERE name=?")) {
            ps.setString(1,name);
            return ps.executeUpdate()==1;
        }
    }
}
