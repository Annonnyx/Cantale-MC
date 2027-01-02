package fr.cantale.plugin.auction;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.rank.PlayerRank;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AuctionManager {

    private final CantalePlugin plugin;
    private final AuctionDAO auctionDAO;
    private final Map<Integer, AuctionListing> activeListings;
    private final Map<UUID, Set<Material>> playerItemTypes;
    private static final long DEFAULT_DURATION_MS = 7 * 24 * 60 * 60 * 1000L; // 7 jours

    public AuctionManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.auctionDAO = new AuctionDAO(plugin);
        this.activeListings = new ConcurrentHashMap<>();
        this.playerItemTypes = new ConcurrentHashMap<>();
    }

    public boolean sellItem(Player player, ItemStack handItem, int quantity, double pricePerUnit) {
        UUID uuid = player.getUniqueId();

        if (handItem == null || handItem.getType().isAir() || handItem.getAmount() <= 0
                || !handItem.equals(player.getInventory().getItemInMainHand())
                || plugin.getMinigameManager().isInEvent(uuid)) {
            plugin.messages().send(player, "auction.hand");
            return false;
        }

        // Snapshot AVANT toute mutation : setAmount(0) transforme le stack Bukkit en AIR.
        Material soldType = handItem.getType();
        ItemStack listingStack = handItem.clone();
        listingStack.setAmount(quantity);

        // Vérifier max types d'items (dépend du grade)
        PlayerRank rank = plugin.getRankManager().getRank(player);
        int maxListings;
        if (rank == PlayerRank.ADMIN || rank == PlayerRank.OWNER) {
            maxListings = rank.getMaxAhListings();
        } else {
            int prestige = fr.cantale.plugin.prestige.PrestigeRules.ahListings(
                    plugin.getPrestigeManager() == null ? 0
                            : plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId()));
            int bonus = plugin.getSubscriptionManager() == null ? 0
                    : fr.cantale.plugin.rank.SubscriptionRules.ahBonus(
                            plugin.getSubscriptionManager().perkRank(player.getUniqueId()));
            maxListings = prestige + bonus;
        }
        Set<Material> playerTypes = playerItemTypes.computeIfAbsent(uuid, k -> new HashSet<>());
        if (!playerTypes.contains(soldType) && playerTypes.size() >= maxListings) {
            plugin.messages().send(player, "auction.limit", maxListings);
            return false;
        }

        int available = handItem.getAmount();
        if (quantity <= 0 || quantity > available) {
            plugin.messages().send(player, "auction.short", available);
            return false;
        }

        if (!ListingPurchase.validPrice(pricePerUnit)) {
            plugin.messages().send(player, "auction.price");
            return false;
        }

        AuctionListing listing = new AuctionListing(uuid, player.getName(), listingStack, quantity, pricePerUnit, DEFAULT_DURATION_MS);
        int id = auctionDAO.createListing(listing);
        if (id > 0) {
            listing.setId(id);
            activeListings.put(id, listing);
            playerTypes.add(soldType);

            consumeFromMainHand(player, quantity);

            plugin.messages().send(player, "auction.listed", soldType.name(), quantity, formatPrice(pricePerUnit));
            return true;
        }

        plugin.messages().send(player, "auction.error");
        return false;
    }

    /** Retire {@code quantity} de la main principale sans laisser un stack AIR fantôme. */
    private static void consumeFromMainHand(Player player, int quantity) {
        PlayerInventory inv = player.getInventory();
        ItemStack hand = inv.getItemInMainHand();
        if (hand == null || hand.getType().isAir()) return;

        int left = hand.getAmount() - quantity;
        if (left <= 0) {
            inv.setItemInMainHand(null);
        } else {
            hand.setAmount(left);
            inv.setItemInMainHand(hand);
        }
    }

    public static String formatPrice(double price) {
        if (Math.floor(price) == price) {
            return String.valueOf((long) price);
        }
        return String.format(Locale.US, "%.2f", price);
    }

    public boolean buyItem(Player player, int listingId, int quantity) {
        AuctionListing listing = activeListings.get(listingId);
        if (listing == null) {
            plugin.messages().send(player, "auction.gone");
            return false;
        }

        synchronized (listing) {
            if (listing.isExpired() || listing.isSold() || activeListings.get(listingId)!=listing) {
                plugin.messages().send(player,"auction.gone");
                return false;
            }
            if (listing.getSellerUuid().equals(player.getUniqueId())) {
                plugin.messages().send(player,"auction.self");
                return false;
            }
            double total=listing.getTotalPrice();
            if (quantity<=0 || quantity!=listing.getQuantity() || !Double.isFinite(total) || total<=0) {
                plugin.messages().send(player,"auction.quantity");
                return false;
            }
            ItemStack item=listing.getItem().clone();
            item.setAmount(quantity);
            if(!fits(player,item))return false;
            double net=net(listing.getSellerUuid(),total);
            try(var conn=plugin.getDatabaseManager().getConnection()){
                var result=AuctionSale.buy(conn,listingId,listing.getSellerUuid(),player.getUniqueId(),quantity,
                        listing.getPricePerUnit(),net,System.currentTimeMillis()/1000);
                if(result!=ListingPurchase.Status.PURCHASED){
                    plugin.messages().send(player,result==ListingPurchase.Status.INSUFFICIENT_FUNDS?
                            "auction.funds":"auction.gone");
                    if(result==ListingPurchase.Status.UNAVAILABLE)activeListings.remove(listingId,listing);
                    return false;
                }
            }catch(java.sql.SQLException ex){
                plugin.getLogger().warning("Achat HDV interrompu "+listingId+" · "+ex.getMessage());
                plugin.messages().send(player,"auction.busy");
                return false;
            }
            listing.setBuyerUuid(player.getUniqueId());
            listing.setQuantity(0);
            activeListings.remove(listingId);
            removePlayerItemType(listing.getSellerUuid(),listing.getItemType());
            player.getInventory().addItem(item);
            plugin.messages().send(player,"auction.bought",item.getType().name(),quantity,formatPrice(total));
            var seller=plugin.getServer().getPlayer(listing.getSellerUuid());
            if(seller!=null){
                String notice="HDV · Vente de "+quantity+" × "+item.getType().name()+" · +"+formatPrice(net)+" Cantox";
                if(!plugin.getClientMapBridge().notice(seller,notice,false))seller.sendMessage("§6"+notice);
            }
            return true;
        }
    }

    public double net(UUID seller,double total){
        int n=plugin.getSkillService()==null ? 0 :
                plugin.getSkillService().countFactionOf(seller,fr.cantale.plugin.skills.Skill.NEGOCIANT);
        return ListingPurchase.sellerProceeds(total,n);
    }

    private boolean fits(Player player,ItemStack item){
        if(plugin.getMinigameManager().isInEvent(player.getUniqueId())){
            player.sendMessage("§eTermine ta partie avant de récupérer un lot.");
            return false;
        }
        int needed=item.getAmount();
        for(ItemStack slot:player.getInventory().getStorageContents()){
            if(slot==null || slot.isEmpty())needed-=item.getMaxStackSize();
            else if(slot.isSimilar(item))needed-=Math.max(0,item.getMaxStackSize()-slot.getAmount());
            if(needed<=0)return true;
        }
        player.sendMessage("§eLibère de la place pour l’intégralité du lot.");
        return false;
    }

    public AuctionListing getListing(int listingId) {
        return activeListings.get(listingId);
    }

    public boolean cancelListing(Player player, int listingId) {
        AuctionListing listing = activeListings.get(listingId);
        if (listing == null) {
            plugin.messages().send(player, "auction.gone");
            return false;
        }

        if (!listing.getSellerUuid().equals(player.getUniqueId())) {
            plugin.messages().send(player, "auction.not-yours");
            return false;
        }

        synchronized (listing) {
            if (!activeListings.containsKey(listingId) || listing.isSold()) {
                plugin.messages().send(player, "auction.sold");
                return false;
            }

            ItemStack item = listing.getItem().clone();
            item.setAmount(listing.getQuantity());
            if(!fits(player,item) || !auctionDAO.deleteListing(listingId))return false;
            activeListings.remove(listingId);
            removePlayerItemType(player.getUniqueId(), listing.getItemType());
            player.getInventory().addItem(item);
        }

        plugin.messages().send(player, "auction.cancelled");
        return true;
    }

    public List<AuctionListing> getActiveListings() {
        return activeListings.values().stream().filter(l->!l.isExpired() && !l.isSold())
                .sorted(Comparator.comparingInt(AuctionListing::getId).reversed()).toList();
    }

    public List<AuctionListing> getPlayerListings(UUID uuid) {
        List<AuctionListing> listings = new ArrayList<>();
        for (AuctionListing listing : activeListings.values()) {
            if (listing.getSellerUuid().equals(uuid) && !listing.isSold()) {
                listings.add(listing);
            }
        }
        listings.sort(Comparator.comparingInt(AuctionListing::getId).reversed());
        return listings;
    }

    public int getPlayerListingCount(UUID uuid) {
        Set<Material> types = playerItemTypes.get(uuid);
        return types != null ? types.size() : 0;
    }

    private void removePlayerItemType(UUID uuid, Material type) {
        Set<Material> types = playerItemTypes.get(uuid);
        if (types != null) {
            boolean stillHasType = false;
            for (AuctionListing listing : activeListings.values()) {
                if (listing.getSellerUuid().equals(uuid) && listing.getItemType() == type && !listing.isSold()) {
                    stillHasType = true;
                    break;
                }
            }
            if (!stillHasType) {
                types.remove(type);
            }
        }
    }

    public void loadListings() {
        List<AuctionListing> listings = auctionDAO.getActiveListings();
        for (AuctionListing listing : listings) {
            if (!listing.isSold()) {
                activeListings.put(listing.getId(), listing);
                playerItemTypes.computeIfAbsent(listing.getSellerUuid(), k -> new HashSet<>())
                        .add(listing.getItemType());
            }
        }
    }

    public void cleanupExpired() {
        Iterator<AuctionListing> it = activeListings.values().iterator();
        while (it.hasNext()) {
            AuctionListing listing = it.next();
            if (listing.isExpired() && !listing.isSold()) {
                Player seller = plugin.getServer().getPlayer(listing.getSellerUuid());
                if (seller == null || !seller.isOnline()) {
                    continue;
                }
                synchronized (listing) {
                    if (!activeListings.containsKey(listing.getId()) || listing.isSold()) {
                        it.remove();
                        continue;
                    }
                    ItemStack item = listing.getItem().clone();
                    item.setAmount(listing.getQuantity());
                    if(!fits(seller,item) || !auctionDAO.deleteListing(listing.getId()))continue;
                    seller.getInventory().addItem(item);
                    it.remove();
                    removePlayerItemType(listing.getSellerUuid(), listing.getItemType());
                }
            }
        }
    }
}
