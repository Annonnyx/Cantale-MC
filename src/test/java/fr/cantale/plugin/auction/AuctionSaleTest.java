package fr.cantale.plugin.auction;

import org.junit.jupiter.api.*;
import java.sql.*;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static fr.cantale.plugin.auction.ListingPurchase.Status.*;

class AuctionSaleTest {
    private final UUID seller=UUID.randomUUID(), a=UUID.randomUUID(), b=UUID.randomUUID();
    private Connection db;
    private String url;
    @BeforeEach void setup(TestInfo info) throws Exception {
        url=System.getenv("CANTALE_LEDGER_TEST_URL");
        if(url!=null && !url.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/braise_test_[a-z0-9]+"))
            throw new IllegalArgumentException("Schéma local isolé requis");
        boolean concurrent=info.getTestMethod().orElseThrow().getName().equals("twoSimultaneousBuyers");
        if(url==null) url=concurrent?"jdbc:sqlite:"+System.getProperty("java.io.tmpdir")+"/auction-"+seller+".db":"jdbc:sqlite::memory:";
        db=connect();
        String create=concurrent?"CREATE TABLE ":"CREATE TEMPORARY TABLE ";
        try(var s=db.createStatement()){
            s.execute(create+"players(uuid VARCHAR(36) PRIMARY KEY,balance REAL,balance_peak REAL)");
            s.execute(create+"auction_listings(id INTEGER PRIMARY KEY,seller_uuid VARCHAR(36),buyer_uuid VARCHAR(36),quantity INTEGER,price_per_unit REAL,expires_at BIGINT)");
            s.execute("INSERT INTO players VALUES('"+seller+"',0,0),('"+a+"',100,100),('"+b+"',90,90)");
            s.execute("INSERT INTO auction_listings VALUES(1,'"+seller+"',NULL,4,20,600)");
        }
    }
    Connection connect()throws SQLException{
        return url.startsWith("jdbc:sqlite:")?DriverManager.getConnection(url):
                DriverManager.getConnection(url,"braise",System.getenv("CANTALE_LEDGER_TEST_PASSWORD"));
    }
    @AfterEach void close() throws Exception { if(db!=null)db.close(); }
    double balance(UUID id) throws SQLException {
        try(var s=db.createStatement();var rs=s.executeQuery("SELECT balance FROM players WHERE uuid='"+id+"'")){
            assertTrue(rs.next());return rs.getDouble(1);
        }
    }
    ListingPurchase.Status buy(UUID id)throws SQLException{
        return AuctionSale.buy(db,1,seller,id,4,20,76,500);
    }
    @Test void noPartialOrStaleOrder()throws Exception{
        assertEquals(UNAVAILABLE,AuctionSale.buy(db,1,seller,a,1,20,19,500));
        assertEquals(UNAVAILABLE,AuctionSale.buy(db,1,seller,a,4,21,76,500));
        assertEquals(UNAVAILABLE,AuctionSale.buy(db,1,seller,a,4,20,76,600));
        assertEquals(OWN_LISTING,buy(seller));
        assertEquals(100,balance(a));
        assertEquals(PURCHASED,buy(a));
        assertEquals(UNAVAILABLE,buy(b));
        assertEquals(76,balance(seller));assertEquals(20,balance(a));assertEquals(90,balance(b));
    }
    @Test void rollbackInsufficientFundsAndFailedCredit()throws Exception{
        try(var s=db.createStatement()){
            s.execute("UPDATE players SET balance=45 WHERE uuid='"+a+"'");
            assertEquals(INSUFFICIENT_FUNDS,buy(a));
            s.execute("DELETE FROM players WHERE uuid='"+seller+"'");
            assertThrows(SQLException.class,()->buy(b));
            assertEquals(90,balance(b));
            s.execute("INSERT INTO players VALUES('"+seller+"',0,0)");
            assertEquals(PURCHASED,buy(b));
            assertEquals(10,balance(b));
        }
    }
    @Test void twoSimultaneousBuyers()throws Exception{
        var barrier=new CyclicBarrier(2);
        try(var other=connect();var pool=Executors.newFixedThreadPool(2)){
            var first=pool.submit(()->{barrier.await();return buy(a);});
            var second=pool.submit(()->{barrier.await();return AuctionSale.buy(other,1,seller,b,4,20,76,500);});
            assertEquals(java.util.Set.of(PURCHASED,UNAVAILABLE),java.util.Set.of(first.get(),second.get()));
            assertEquals(76,balance(seller));assertEquals(110,balance(a)+balance(b));
        }
    }
}
