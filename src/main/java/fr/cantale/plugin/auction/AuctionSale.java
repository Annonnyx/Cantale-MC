package fr.cantale.plugin.auction;

import fr.cantale.plugin.database.PlayerBalanceRepository;
import fr.cantale.plugin.database.SqlTransaction;
import java.sql.*;
import java.util.UUID;
import static fr.cantale.plugin.auction.ListingPurchase.Status;

/** Un lot, deux soldes, une transaction. Ne publie rien dans le cache avant le commit. */
public final class AuctionSale {
    private AuctionSale() {}
    public static Status buy(Connection c,int id,UUID seller,UUID buyer,int qty,double unit,double net,long now)
            throws SQLException {
        if(seller.equals(buyer)) return Status.OWN_LISTING;
        double total=unit*qty;
        if(qty<=0 || total<=0 || !Double.isFinite(total) || !Double.isFinite(net) || net<=0 || net>total)
            return Status.INVALID_QUANTITY;
        try {
            return SqlTransaction.execute(c,()->{
            try(var ps=c.prepareStatement("""
                UPDATE auction_listings SET quantity=0,buyer_uuid=?
                WHERE id=? AND seller_uuid=? AND buyer_uuid IS NULL AND quantity=? AND price_per_unit=? AND expires_at>?
                """)){
                ps.setString(1,buyer.toString());
                ps.setInt(2,id);
                ps.setString(3,seller.toString());
                ps.setInt(4,qty);
                ps.setDouble(5,unit);
                ps.setLong(6,now);
                if(ps.executeUpdate()!=1)return Status.UNAVAILABLE;
            }
            if(!PlayerBalanceRepository.applyDelta(c,buyer,-total))throw new SQLException("Solde insuffisant","45001");
            if(!PlayerBalanceRepository.applyDelta(c,seller,net))throw new SQLException("Vendeur indisponible");
            return Status.PURCHASED;
            });
        }catch(SQLException ex){
            if("45001".equals(ex.getSQLState()))return Status.INSUFFICIENT_FUNDS;
            throw ex;
        }
    }
}
