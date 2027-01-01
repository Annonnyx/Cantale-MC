package fr.cantale.plugin.discord;

import fr.cantale.plugin.database.DiscordLinkRepository;
import fr.cantale.plugin.discord.host.DiscordDatabase;
import fr.cantale.plugin.discord.host.DiscordHost;
import org.junit.jupiter.api.*;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.util.*;

import static fr.cantale.plugin.database.DiscordLinkRepository.Status.*;
import static org.junit.jupiter.api.Assertions.*;

/** Hébergeur sans JDA, aucun jeton, base SQLite privée en mémoire. */
class OfflineLinkTicketTest {
    private final UUID player = UUID.randomUUID();
    private final String url = "jdbc:sqlite:file:" + player + "?mode=memory&cache=shared";
    private final DiscordLinkRepository.Account account = new DiscordLinkRepository.Account("10000000000000001","test","Test");
    private final List<String> notifications = new ArrayList<>();
    private DiscordHost host;
    private DiscordLinkService links;
    private Connection db;

    @BeforeEach void setup() throws SQLException {
        db = DriverManager.getConnection(url);
        var database = new DiscordDatabase() {
            public Connection getConnection() {
                try { return DriverManager.getConnection(url); }
                catch (SQLException ex) { throw new AssertionError(ex); }
            }
            public boolean isSQLite() { return true; }
        };
        host = (DiscordHost) Proxy.newProxyInstance(DiscordHost.class.getClassLoader(), new Class<?>[]{DiscordHost.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getDatabaseManager" -> database;
                    case "getDiscordBot" -> null;
                    case "runSync" -> { ((Runnable)args[0]).run(); yield null; }
                    case "notifyOnlinePlayer" -> notifications.add((String)args[1]);
                    case "getLogger" -> java.util.logging.Logger.getAnonymousLogger();
                    default -> throw new AssertionError("Action non prévue " + method.getName());
                });
        links = new DiscordLinkService(host);
        try (var s = db.createStatement()) {
            s.execute("CREATE TABLE players(uuid TEXT PRIMARY KEY, username TEXT)");
            s.execute("CREATE TABLE link_codes(code TEXT PRIMARY KEY,uuid TEXT,player_name TEXT,used INT DEFAULT 0,expires_at INT)");
            s.execute("CREATE TABLE discord_links(discord_id TEXT PRIMARY KEY,uuid TEXT UNIQUE,discord_username TEXT,discord_display_name TEXT,linked_at INT)");
            s.execute("CREATE TABLE legendary_tickets(id INTEGER PRIMARY KEY,player_uuid TEXT,player_name TEXT,ticket_number TEXT UNIQUE,discord_id TEXT,status TEXT)");
        }
        BotStore.initialize(db);
        BotStore.update(db,"INSERT INTO players VALUES(?, 'Alex')",player.toString());
        code("FAUX01",600);
        BotStore.update(db,"INSERT INTO legendary_tickets VALUES(1,?,'Alex','LT-00001',NULL,'PENDING')", player.toString());
    }

    void code(String code,int delay) throws SQLException {
        BotStore.update(db,"INSERT INTO link_codes VALUES(?,?,'Alex',0,?)",code,player.toString(),System.currentTimeMillis()/1000+delay);
    }

    @AfterEach void close() throws SQLException { db.close(); }

    @Test void refusExpirationEtRejeu() throws SQLException {
        code("EXPIRE",-1);
        assertEquals(INVALID,links.redeem("EXPIRE","Alex","",account).status());
        assertEquals(INVALID,links.redeem("FAUX01","Inconnu","",account).status());
        assertEquals(LINKED,links.redeem("FAUX01","alex","",account).status());
        assertEquals(INVALID,links.redeem("FAUX01","Alex","",account).status());
        code("FAUX02",600);
        assertEquals(CONFLICT,links.redeem("FAUX02","Alex","",account).status());
        assertEquals(account.id(),links.getLinkInfo(player.toString()).discordId());
        assertTrue(links.unlinkByUuid(player.toString(),"Alex").success());
        assertFalse(links.getLinkInfo(player.toString()).isLinked());
        assertEquals(INVALID,links.redeem("FAUX02","Alex","",account).status());
        assertEquals(1,RoleCleanup.reserve(db,System.currentTimeMillis()).size());
    }

    @Test void ticketEnAttentePuisRepriseUnique() throws SQLException {
        var tickets = new LegendaryTickets(host);
        tickets.openDiscordTicket(player,"Alex","LT-00001",null);
        assertEquals(1,notifications.size());
        assertTrue(notifications.getFirst().contains("LT-00001"));
        assertTrue(LegendaryTickets.pending(db).isEmpty());
        assertEquals(LINKED,links.redeem("FAUX01","Alex","",account).status());
        var request = LegendaryTickets.pending(db).getFirst();
        assertEquals(account.id(),request.discord());
        String key = "legendary/" + request.ticket();
        assertTrue(BotStore.reserve(db,key,"a",100,900000));
        assertFalse(BotStore.reserve(db,key,"b",101,900000));
        assertFalse(LegendaryTickets.privateAccess(false,true));
        assertFalse(LegendaryTickets.privateAccess(true,false));
        assertTrue(LegendaryTickets.privateAccess(true,true));
        assertEquals(0,LegendaryTickets.confirm(db,request.ticket(),player,"autre"));
        assertEquals(1,LegendaryTickets.confirm(db,request.ticket(),player,request.discord()));
        assertEquals(0,LegendaryTickets.confirm(db,request.ticket(),player,request.discord()));
        assertTrue(LegendaryTickets.pending(db).isEmpty());
    }

    @Test void deliaisonAvantRetourDuSalon() throws SQLException {
        assertEquals(LINKED,links.redeem("FAUX01","Alex","",account).status());
        var request=LegendaryTickets.pending(db).getFirst();
        assertTrue(links.unlinkByUuid(player.toString(),"Alex").success());
        assertEquals(0,LegendaryTickets.confirm(db,request.ticket(),player,request.discord()));
        assertTrue(LegendaryTickets.pending(db).isEmpty());
    }
}
