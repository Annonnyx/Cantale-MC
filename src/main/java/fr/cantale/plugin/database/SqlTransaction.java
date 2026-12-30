package fr.cantale.plugin.database;

import java.sql.Connection;
import java.sql.SQLException;

/** Le propriétaire fournit une connexion indépendante et la ferme après l'opération. */
public final class SqlTransaction {
    private SqlTransaction() {}

    @FunctionalInterface
    public interface Work<T> {
        T run() throws SQLException;
    }

    public static <T> T execute(Connection conn, Work<T> work) throws SQLException {
        if (conn == null || !conn.getAutoCommit()) throw new SQLException("Connexion indépendante requise");
        conn.setAutoCommit(false);
        T result;
        try {
            result = work.run();
            conn.commit();
        } catch (SQLException | RuntimeException error) {
            try {
                conn.rollback();
            } catch (SQLException rollback) {
                error.addSuppressed(rollback);
                // Ne jamais réactiver l'auto-commit sur une transaction potentiellement ouverte.
                throw error;
            }
            conn.setAutoCommit(true);
            throw error;
        }
        conn.setAutoCommit(true);
        return result;
    }
}
