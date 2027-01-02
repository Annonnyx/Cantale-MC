package fr.cantale.plugin.boutique;

import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class RouletteDeliveryTest {
    private Connection db;
    private final UUID owner=UUID.randomUUID();
    private boolean sqlite;
    @BeforeEach void setup()throws Exception{
        String url=System.getenv("CANTALE_LEDGER_TEST_URL");
        sqlite=url==null;
        if(!sqlite && !url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/braise_test_[a-z0-9]+"))
            throw new IllegalArgumentException("Schéma local isolé requis");
        db=sqlite?DriverManager.getConnection("jdbc:sqlite::memory:"):
            DriverManager.getConnection(url,"braise",System.getenv("CANTALE_LEDGER_TEST_PASSWORD"));
        try(var s=db.createStatement()){
            s.execute("CREATE TEMPORARY TABLE players(uuid VARCHAR(36) PRIMARY KEY,couronnes INT,roulette_rank VARCHAR(32),roulette_until BIGINT)");
            s.execute("INSERT INTO players VALUES('"+owner+"',0,'NONE',0)");
            s.execute("CREATE TEMPORARY TABLE shop_roulette_spins(id INT PRIMARY KEY,player_uuid VARCHAR(36),prize_id VARCHAR(32),delivered INT)");
            s.execute("CREATE TEMPORARY TABLE cantale_deliveries(token VARCHAR(36) PRIMARY KEY,owner VARCHAR(36),origin VARCHAR(96),stack BLOB)");
            s.execute("CREATE TEMPORARY TABLE custom_tags(tag_id VARCHAR(32) PRIMARY KEY,display_name VARCHAR(64))");
            s.execute("CREATE TEMPORARY TABLE player_unlocked_tags(uuid VARCHAR(36),tag_id VARCHAR(32),PRIMARY KEY(uuid,tag_id))");
            s.execute("CREATE TEMPORARY TABLE player_cosmetics(uuid VARCHAR(36),cosmetic_id VARCHAR(32),kind VARCHAR(32),equipped INT,unlocked_at BIGINT,PRIMARY KEY(uuid,cosmetic_id))");
            String[] ids={"crowns_8","vote_key","tag_braise","tag_braise","aura_forge","aura_forge","vip_7","aventurier_7"};
            for(int i=0;i<ids.length;i++)s.execute("INSERT INTO shop_roulette_spins VALUES("+i+",'"+owner+"','"+ids[i]+"',0)");
        }
    }
    @AfterEach void close()throws Exception{if(db!=null)db.close();}
    private boolean claim(int id,String code,byte[] key)throws Exception{
        return RouletteDelivery.settle(db,sqlite,owner,id,RouletteRules.byId(code),key,1800000000L);
    }
    @Test void ownerPrizeAndRetry()throws Exception{
        assertFalse(claim(0,"crowns_45",null));
        assertFalse(RouletteDelivery.settle(db,sqlite,UUID.randomUUID(),0,RouletteRules.byId("crowns_8"),null,10));
        assertTrue(claim(0,"crowns_8",null));assertFalse(claim(0,"crowns_8",null));
        assertTrue(claim(2,"tag_braise",null));assertTrue(claim(3,"tag_braise",null));
        assertTrue(claim(4,"aura_forge",null));assertTrue(claim(5,"aura_forge",null));
        assertTrue(claim(6,"vip_7",null));assertTrue(claim(7,"aventurier_7",null));
        try(var s=db.createStatement();var rs=s.executeQuery("SELECT couronnes,roulette_rank,roulette_until FROM players")){
            assertTrue(rs.next());assertEquals(43,rs.getInt(1));assertEquals("VIP",rs.getString(2));
            assertEquals(1800000000L+14*86400,rs.getLong(3));
        }
    }
    @Test void rollbackAndDeliverLegacyPrizeOnce()throws Exception{
        assertThrows(SQLException.class,()->claim(1,"vote_key",null));
        byte[] key={1,2,3};
        assertTrue(claim(1,"vote_key",key));assertFalse(claim(1,"vote_key",key));
        try(var s=db.createStatement();var rs=s.executeQuery("SELECT owner,stack FROM cantale_deliveries")){
            assertTrue(rs.next());assertEquals(owner.toString(),rs.getString(1));assertArrayEquals(key,rs.getBytes(2));assertFalse(rs.next());
        }
    }
}
