package fr.cantale.plugin.siege;

import java.sql.DriverManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SiegeImpactTest {
    @Test void overlappingImpactsKeepTheOriginalBlockPerSession() throws Exception {
        String url = System.getenv("CANTALE_TEST_MYSQL_URL");
        boolean sqlite = url == null;
        if (!sqlite) assertTrue(url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/cantale_test[_a-z0-9]*"));
        try (var db = sqlite ? DriverManager.getConnection("jdbc:sqlite::memory:")
                : DriverManager.getConnection(url, System.getenv("CANTALE_TEST_MYSQL_USER"),
                        System.getenv("CANTALE_TEST_MYSQL_PASSWORD"))) {
            try (var stmt = db.createStatement()) {
                stmt.execute(SiegeRepository.createBlocksSql(sqlite).replace("CREATE TABLE IF NOT EXISTS", "CREATE TEMPORARY TABLE"));
            }
            var stone = new SiegeRepository.BlockRow(0, "build", -2, 70, 5, "STONE", "minecraft:stone");
            var wall = new SiegeRepository.BlockRow(0, "build", -2, 70, 5, "DIRT", "minecraft:dirt");
            var glass = new SiegeRepository.BlockRow(0, "build", -2, 71, 5, "GLASS", "minecraft:glass");
            SiegeRepository.recordImpact(db, sqlite, 1, List.of(stone, glass));
            SiegeRepository.recordImpact(db, sqlite, 1, List.of(wall));
            SiegeRepository.recordImpact(db, sqlite, 2, List.of(wall));
            var rows = SiegeRepository.nextUnrestored(db, 1, 10);
            assertEquals(2, rows.size());
            assertEquals("STONE", rows.getFirst().material());
            assertEquals("GLASS", rows.getLast().material());
            assertEquals("DIRT", SiegeRepository.nextUnrestored(db, 2, 10).getFirst().material());
        }
    }
}
