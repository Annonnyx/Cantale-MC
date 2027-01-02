package fr.cantale.plugin.database;

import org.junit.jupiter.api.*;
import java.sql.*;
import static org.junit.jupiter.api.Assertions.*;

class TerritoryLedgerTest {
    private Connection db;
    private boolean sqlite;
    private static final long NOW=1800000000L, DAY=TerritoryLedger.DAY;
    @BeforeEach void setup() throws Exception {
        String url=System.getenv("CANTALE_LEDGER_TEST_URL");
        sqlite=url==null;
        if(!sqlite && !url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/braise_test_[a-z0-9]+"))
            throw new IllegalArgumentException("Schéma local isolé requis");
        db=sqlite?DriverManager.getConnection("jdbc:sqlite::memory:"):
            DriverManager.getConnection(url,"braise",System.getenv("CANTALE_LEDGER_TEST_PASSWORD"));
        // Un schéma MySQL distinct par exécution, tables de session isolées.
        try(var s=db.createStatement()){
            s.execute("CREATE TEMPORARY TABLE factions(id INTEGER PRIMARY KEY,balance REAL)");
            s.execute("INSERT INTO factions VALUES(1,190),(2,0)");
            s.execute("CREATE TEMPORARY TABLE claims(id INTEGER PRIMARY KEY,faction_id INTEGER,world VARCHAR(64),chunk_x INTEGER,chunk_z INTEGER,created_at BIGINT,pasdic INTEGER)");
            s.execute("CREATE TEMPORARY TABLE heritage_chunks(world VARCHAR(64),chunk_x INTEGER,chunk_z INTEGER)");
            s.execute("INSERT INTO heritage_chunks VALUES('build',40,0)");
            for(int i=1;i<=40;i++)s.execute("INSERT INTO claims VALUES("+i+",1,'build',"+i+",0,10,"+(i==39?1:0)+")");
            s.execute("INSERT INTO claims VALUES(41,2,'build',41,0,20,0)");
            s.execute(sqlite?TerritoryLedger.SCHEMA:TerritoryLedger.SCHEMA.replace("CREATE TABLE","CREATE TEMPORARY TABLE")
                    .replace(",\n    FOREIGN KEY (faction_id) REFERENCES factions(id) ON DELETE CASCADE",""));
        }
    }
    @AfterEach void close() throws Exception { if(db!=null)db.close(); }
    private TerritoryLedger.Result settle(long hours)throws SQLException{
        return TerritoryLedger.settle(db,1,NOW+3600*hours,0,sqlite);
    }
    private int count()throws SQLException{
        try(var s=db.createStatement();var rs=s.executeQuery("SELECT COUNT(*) FROM claims WHERE faction_id=1")){
            rs.next();return rs.getInt(1);
        }
    }
    private boolean canExpand()throws SQLException{
        return SqlTransaction.execute(db,()->TerritoryLedger.canAdd(db,1,sqlite));
    }
    @Test void partialPaymentAndRestart() throws Exception {
        var grace=settle(0);
        assertTrue(grace.state().overdue());
        assertTrue(canExpand());
        assertEquals(200,grace.tax());
        assertNull(settle(23));
        var after=settle(24);
        assertEquals(38,count());
        assertEquals(38,after.removed().getFirst().getId());
        assertEquals(37,after.removed().getLast().getId());
        assertEquals(190,after.balance());
        assertFalse(canExpand());
        assertNull(settle(24));
        assertNull(settle(47));
        assertEquals(0,settle(48).balance());
        assertEquals(38,count());
        assertTrue(canExpand());
        assertNull(settle(48));
    }
    @Test void emptyBankFivePerDayAndFloor()throws Exception{
        db.createStatement().execute("UPDATE factions SET balance=0");
        settle(0);
        for(int i=1;i<=5;i++){
            assertEquals(5,settle(i*24).removed().size());
            assertEquals(40-i*5,count());
            assertFalse(canExpand());
        }
        assertEquals(0,settle(144).tax());
        assertTrue(canExpand());
        assertEquals(15,count());
    }
    @Test void noBackbillingAndPaymentDuringGrace()throws Exception{
        settle(0);
        db.createStatement().execute("UPDATE factions SET balance=210 WHERE id=1");
        assertEquals(10,settle(120).balance());
        assertEquals(40,count());
        assertNull(settle(120));
    }
    @Test void merchantsReduceTaxBeforeCollection()throws Exception{
        var result=TerritoryLedger.settle(db,1,NOW,6,sqlite);
        assertEquals(160,result.tax());
        assertEquals(30,result.balance());
        assertEquals(40,count());
    }
    @Test void failedWriteRollsBackRemoval()throws Exception{
        settle(0);
        db.createStatement().execute("UPDATE factions SET balance=0");
        if(sqlite)db.createStatement().execute("CREATE TEMP TRIGGER refused BEFORE UPDATE ON territory_dues BEGIN SELECT RAISE(ABORT,'test'); END");
        else db.createStatement().execute("ALTER TABLE territory_dues ADD CHECK (suspended=0)");
        assertThrows(SQLException.class,()->settle(24));
        assertEquals(40,count());
        assertTrue(canExpand());
        assertEquals(NOW+DAY,TerritoryLedger.state(db,1).due());
    }
}
