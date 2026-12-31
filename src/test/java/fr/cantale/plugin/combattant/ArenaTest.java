package fr.cantale.plugin.combattant;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import java.util.*;

class ArenaTest {
    private final UUID world = UUID.randomUUID(), a = UUID.randomUUID(), b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID(), d = UUID.randomUUID(), viewer = UUID.randomUUID();
    private final Arena.Box pit = Arena.Box.between(4,70,6,-5,64,-4);
    private final Arena arena = new Arena("Colisee",world,pit,pit.expand(16),Map.of(),null);

    @Test void blockCornersAreInclusiveInEitherOrder() {
        assertTrue(pit.contains(-5,64,-4));
        assertTrue(pit.contains(4.99,70.99,6.99));
        assertFalse(pit.contains(-5.001,64,0));
        assertFalse(pit.contains(5,64,0));
        assertFalse(pit.contains(0,71,0));
        assertFalse(pit.contains(0,64,-4.01));
        assertTrue(arena.audience().contains(-21,64,0));
        assertFalse(arena.audience().contains(-21.1,64,0));
    }

    @Test void defaultHeightOnlyForFlatSelection() {
        var flat=Arena.Box.between(0,64,0,9,64,9).withDefaultHeight();
        assertTrue(flat.contains(0,75.99,0));
        assertFalse(flat.contains(0,76,0));
        assertEquals(pit,pit.withDefaultHeight());
    }

    @Test void bothCommandsRemainAdminOnly() throws Exception {
        try (var stream=getClass().getResourceAsStream("/plugin.yml")) {
            assertNotNull(stream);
            var yaml = new org.bukkit.configuration.file.YamlConfiguration();
            yaml.load(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8));
            for (String command : List.of("arene","combattant"))
                assertEquals("cantale.admin",yaml.getString("commands."+command+".permission"));
            assertTrue(yaml.getStringList("commands.combattant.aliases").contains("combatant"));
        }
    }

    @Test void definitionsRejectBadGeometryAndSpawns() {
        assertThrows(IllegalArgumentException.class, () -> arena.withAudience(Arena.Box.between(0,0,0,1,1,1)));
        assertThrows(IllegalArgumentException.class, () -> arena.withSpawn("red",new Arena.Point(6,64,0,0,0)));
        assertThrows(IllegalArgumentException.class, () -> new Arena("X",world,Arena.Box.between(0,64,0,5,64,5),pit,Map.of(),null));
        assertThrows(IllegalArgumentException.class, () -> new Arena("A A",world,pit,pit,Map.of(),null));
        assertTrue(arena.overlaps(arena));
        assertFalse(arena.overlaps(new Arena("Other",UUID.randomUUID(),pit,pit,Map.of(),null)));
        var far = Arena.Box.between(70,80,70,100,100,100);
        assertFalse(arena.overlaps(new Arena("Other",world,far,far,Map.of(),null)));
    }

    @Test void noCombatUntilStartAndNeverAgainstSpectators() {
        var round = new ArenaRound();
        round.register(a,"");
        assertThrows(IllegalStateException.class, () -> round.start(1));
        round.register(b,"");
        assertFalse(round.canHit(a,b,true));
        int token = round.start(2);
        assertFalse(round.canHit(a,b,true));
        assertEquals(1,round.tick(token));
        assertFalse(round.canHit(a,b,true));
        assertEquals(0,round.tick(token));
        assertTrue(round.canHit(a,b,true));
        assertFalse(round.canHit(a,a,true));
        assertFalse(round.canHit(a,b,false));
        assertFalse(round.canHit(a,viewer,true));
        assertFalse(round.canHit(viewer,b,true));
        assertFalse(round.canHit(viewer,d,true));
        round.members.remove(a);
        assertTrue(round.finished());
        assertFalse(round.canHit(a,b,true));
    }

    @Test void pauseInvalidatesCountdownAndPreviousShots() {
        var round = new ArenaRound();
        round.register(a,"");
        round.register(b,"");
        assertThrows(IllegalArgumentException.class, () -> round.start(61));
        int previous = round.start(1);
        String id = round.id;
        round.pause();
        assertTrue(round.frozen());
        assertFalse(round.canHit(a,b,true));
        var current = round.start(2);
        assertNotEquals(id,round.id);
        assertEquals(-1,round.tick(previous));
        assertEquals(1,round.tick(current));
        assertFalse(round.live());
        assertEquals(0,round.tick(current));
        round.pause();
        assertFalse(round.live());
        assertFalse(round.canHit(a,b,true));
    }

    @Test void twoTeamsAndFriendlyFireDoNotChangeVictoryCondition() {
        for (boolean ff : List.of(false,true)) {
            var r = new ArenaRound();
            r.register(a,"gold");
            r.register(b,"gold");
            r.friendlyFire(ff);
            assertThrows(IllegalStateException.class, () -> r.start(0));
            r.register(c,"red");
            r.register(d,"red");
            r.start(0);
            assertTrue(r.canHit(a,c,true));
            assertEquals(ff,r.canHit(a,b,true));
            assertFalse(r.canHit(a,viewer,true));
            assertThrows(IllegalStateException.class, () -> r.register(viewer,"gold"));
            assertThrows(IllegalStateException.class, () -> r.friendlyFire(!ff));
            r.members.remove(d);
            assertFalse(r.finished());
            r.members.remove(c);
            assertTrue(r.finished());
            assertEquals(Set.of(a,b),r.members.keySet());
        }
    }

    @Test void arenaKitAndSpawnsSurviveReload() throws Exception {
        String url=System.getenv("CANTALE_TEST_MYSQL_URL");
        if (url!=null) assertTrue(url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/cantale_test[_a-z0-9]*"));
        try (var db=url==null ? DriverManager.getConnection("jdbc:sqlite::memory:")
                : DriverManager.getConnection(url,System.getenv("CANTALE_TEST_MYSQL_USER"),System.getenv("CANTALE_TEST_MYSQL_PASSWORD"))) {
            assertTrue(ArenaStore.load(db).isEmpty());
            assertTrue(ArenaStore.save(db,arena,true));
            assertEquals(arena,ArenaStore.load(db).get("COLISEE"));
            var next=arena.withSpawn("blue",new Arena.Point(0.5,65,-0.5,120,45)).withKit("k".repeat(90000));
            assertTrue(ArenaStore.save(db,next,false));
            assertEquals(next,ArenaStore.load(db).get("colisee"));
            assertTrue(ArenaStore.remove(db,next.name()));
            assertFalse(ArenaStore.remove(db,next.name()));
            assertTrue(ArenaStore.load(db).isEmpty());
        }
    }
}
