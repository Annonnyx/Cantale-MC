package fr.cantale.plugin.quests;

import java.sql.Connection;
import java.sql.SQLException;

/** Une issue définitive est liée à une instance datée et à son joueur. */
public final class QuestProgressStore {
    private QuestProgressStore() {}

    public static void save(Connection conn, boolean sqlite, String owner, String id, int value,
                            boolean accepted, boolean completed) throws SQLException {
        String sql = "INSERT INTO quest_progress (owner_id,instance_id,amount,accepted,completed) VALUES (?,?,?,?,?) "
                + (sqlite ? """
                  ON CONFLICT(owner_id,instance_id) DO UPDATE SET amount=MAX(amount,excluded.amount),
                  accepted=excluded.accepted, completed=excluded.completed WHERE outcome='' AND completed=0
                  """ : """
                  ON DUPLICATE KEY UPDATE amount=IF(outcome='' AND completed=0,GREATEST(amount,VALUES(amount)),amount),
                  accepted=IF(outcome='' AND completed=0,VALUES(accepted),accepted),
                  completed=IF(outcome='' AND completed=0,VALUES(completed),completed)
                  """);
        try (var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, owner);
            stmt.setString(2, id);
            stmt.setInt(3, value);
            stmt.setInt(4, accepted ? 1 : 0);
            stmt.setInt(5, completed ? 1 : 0);
            stmt.executeUpdate();
        }
    }

    public static boolean finish(Connection conn, String owner, GeneratedQuest quest, int amount,
                                 boolean abandon) throws SQLException {
        if (quest.scope() != QuestScope.SOLO || (!abandon && amount < quest.amount())) return false;
        try (var stmt = conn.prepareStatement("""
                UPDATE quest_progress SET accepted=0,completed=?,amount=?,outcome=?
                WHERE owner_id=? AND instance_id=? AND accepted=1 AND completed=0 AND outcome=''
                """)) {
            stmt.setInt(1, abandon ? 0 : 1);
            stmt.setInt(2, amount);
            stmt.setString(3, abandon ? "ABANDONED" : quest.rare() ? "RARE" : "DONE");
            stmt.setString(4, owner);
            stmt.setString(5, quest.id());
            return stmt.executeUpdate() == 1;
        }
    }
}
