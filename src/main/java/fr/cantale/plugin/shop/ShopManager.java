package fr.cantale.plugin.shop;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.ShopDAO;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/**
 * Logique métier du shop admin : achat/vente avec plafonds quotidiens.
 * Le shop n'est volontairement pas rentable pour le joueur (achat > vente,
 * voir shop.yml) — c'est un plancher de prix + un sink économique, pas un
 * marché équitable (celui-ci reste /ah entre joueurs).
 */
public class ShopManager {

    private final CantalePlugin plugin;
    private final ShopDAO shopDAO;
    private ShopConfig config;

    public ShopManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.shopDAO = new ShopDAO(plugin);
        reload();
    }

    public void reload() {
        ShopConfig newConfig = new ShopConfig(plugin);
        newConfig.load();
        this.config = newConfig;
    }

    public ShopConfig getConfig() {
        return config;
    }

    /** Quantité restante que ce joueur peut encore vendre aujourd'hui pour ce Material, ou -1 si illimité. */
    public int getRemainingSellToday(Player player, Material material) {
        ShopItem item = config.resolve(material);
        if (item == null || item.getDailySellCap() <= 0) return -1;
        int used = shopDAO.getSoldToday(player.getUniqueId(), material);
        return Math.max(0, prestigeSellCap(player, item.getDailySellCap()) - used);
    }

    /** Quantité restante que ce joueur peut encore acheter aujourd'hui pour ce Material, ou -1 si illimité. */
    public int getRemainingBuyToday(Player player, Material material) {
        ShopItem item = config.resolve(material);
        if (item == null || item.getDailyBuyCap() <= 0) return -1;
        int used = shopDAO.getBoughtToday(player.getUniqueId(), material);
        return Math.max(0, item.getDailyBuyCap() - used);
    }

    /**
     * Achète {@code quantity} exemplaires de {@code material} au shop pour {@code player}.
     */
    public ShopResult buy(Player player, Material material, int quantity) {
        if (quantity <= 0) return ShopResult.fail("Quantité invalide.");

        ShopItem item = config.resolve(material);
        if (item == null || !item.isBuyEnabled()) {
            return ShopResult.fail("Cet item n'est pas disponible à l'achat au shop.");
        }

        if (item.getDailyBuyCap() > 0) {
            int already = shopDAO.getBoughtToday(player.getUniqueId(), material);
            int remaining = item.getDailyBuyCap() - already;
            if (remaining <= 0) {
                return ShopResult.fail("Limite quotidienne d'achat atteinte pour cet item (reset à minuit).");
            }
            quantity = Math.min(quantity, remaining);
        }

        ItemStack stack = new ItemStack(material);
        int space=0;
        for(var slot:player.getInventory().getStorageContents()){
            if(slot==null || slot.isEmpty())space+=stack.getMaxStackSize();
            else if(slot.isSimilar(stack))space+=Math.max(0,stack.getMaxStackSize()-slot.getAmount());
        }
        int actuallyBought=Math.min(quantity,space);
        if(actuallyBought==0)return ShopResult.fail("Inventaire plein.");
        double totalPrice=item.getBuyPrice()*actuallyBought;
        if(totalPrice<=0 || !shopDAO.trade(player.getUniqueId(),material,actuallyBought,-totalPrice,item.getDailyBuyCap(),0))
            return ShopResult.fail("Achat refusé. Vérifie ton solde et tes plafonds.");
        for(int left=actuallyBought;left>0;left-=stack.getMaxStackSize()){
            stack.setAmount(Math.min(stack.getMaxStackSize(),left));
            player.getInventory().addItem(stack.clone());
        }
        plugin.getActionLogger().logAction("SHOP_BUY", player.getName(),
                material.name() + " x" + actuallyBought + " pour " + format(totalPrice) + " Cantox");

        return ShopResult.success(actuallyBought, totalPrice);
    }

    /**
     * Vend {@code quantity} exemplaires de {@code material} depuis l'inventaire de {@code player} au shop.
     */
    public ShopResult sell(Player player, Material material, int quantity) {
        return sell(player,material,quantity,false);
    }

    public ShopResult sell(Player player, Material material, int quantity, boolean handOnly) {
        if (quantity <= 0) return ShopResult.fail("Quantité invalide.");

        ShopItem item = config.resolve(material);
        if (item == null || !item.isSellEnabled()) {
            return ShopResult.fail("Cet item n'est pas rachetable par le shop.");
        }

        if (item.getDailySellCap() > 0) {
            int already = shopDAO.getSoldToday(player.getUniqueId(), material);
            int remaining = prestigeSellCap(player, item.getDailySellCap()) - already;
            if (remaining <= 0) {
                return ShopResult.fail("Limite quotidienne de vente atteinte pour cet item (reset à minuit).");
            }
            quantity = Math.min(quantity, remaining);
        }

        var hand=player.getInventory().getItemInMainHand();
        int available = handOnly ? (isSellableStack(hand,material)?hand.getAmount():0) : countSellable(player, material);
        if (available <= 0) {
            return ShopResult.fail("Vous n'avez pas cet item (ou il est protégé/personnalisé).");
        }
        quantity = Math.min(quantity, available);

        int points = plugin.getPrestigeManager() == null ? 0
                : plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId());
        int valueCap = fr.cantale.plugin.prestige.PrestigeRules.dailySellValueCap(points);
        int alreadyValue = shopDAO.getSoldValueToday(player.getUniqueId());
        int remainingValue = valueCap - alreadyValue;
        if (remainingValue <= 0) {
            return ShopResult.fail("Plafond quotidien de vente atteint (" + valueCap + " Cantox, reset à minuit).");
        }
        double unit = item.getSellPrice();
        if (unit > 0) {
            int maxByValue = (int) Math.floor(remainingValue / unit);
            if (maxByValue <= 0) {
                return ShopResult.fail("Plafond quotidien de vente atteint (" + valueCap + " Cantox, reset à minuit).");
            }
            quantity = Math.min(quantity, maxByValue);
        }

        double totalPrice=item.getSellPrice()*quantity;
        int cap=item.getDailySellCap()>0 ? prestigeSellCap(player,item.getDailySellCap()) : 0;
        if(totalPrice<=0 || !shopDAO.trade(player.getUniqueId(),material,quantity,totalPrice,cap,valueCap))
            return ShopResult.fail("Vente non validée. Objets conservés.");
        if(handOnly){
            if(quantity==hand.getAmount())player.getInventory().setItemInMainHand(null);
            else hand.setAmount(hand.getAmount()-quantity);
        }else removeSellable(player,material,quantity);
        if(plugin.getCollectionManager()!=null)plugin.getCollectionManager().set(player.getUniqueId(),
                "money","PEAK",(long)plugin.getEconomyManager().getBalance(player));
        plugin.getActionLogger().logAction("SHOP_SELL", player.getName(),
                material.name() + " x" + quantity + " pour " + format(totalPrice) + " Cantox");

        return ShopResult.success(quantity, totalPrice);
    }

    private int prestigeSellCap(Player player, int baseCap) {
        if (plugin.getPrestigeManager() == null) {
            return baseCap;
        }
        int points = plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId());
        return fr.cantale.plugin.prestige.PrestigeRules.scaledSellCap(baseCap, points);
    }

    /** Vend tout ce qui est rachetable dans l'inventaire, dans la limite des plafonds restants. */
    public ShopResult sellAll(Player player) {
        int sold = 0;
        double earned = 0;
        for (org.bukkit.Material material : org.bukkit.Material.values()) {
            if (countSellable(player, material) <= 0) {
                continue;
            }
            ShopItem item = config.resolve(material);
            if (item == null || !item.isSellEnabled()) {
                continue;
            }
            ShopResult result = sell(player, material, Integer.MAX_VALUE);
            if (result.isSuccess()) {
                sold += result.getQuantity();
                earned += result.getTotal();
            }
        }
        if (sold <= 0) {
            return ShopResult.fail("Rien à vendre dans l'inventaire.");
        }
        int remaining=0;
        for(var stack:player.getInventory().getStorageContents()) if(stack!=null)remaining+=stack.getAmount();
        player.sendMessage("§6Vente · §f"+sold+" objets vendus · +"+format(earned)+" Cantox · "+remaining+" objets conservés");
        return ShopResult.success(sold, earned);
    }

    /** Nombre d'exemplaires réellement vendables (exclut les items custom Cantale et les items renommés). */
    private int countSellable(Player player, Material material) {
        int count = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (!isSellableStack(stack, material)) continue;
            count += stack.getAmount();
        }
        return count;
    }

    private void removeSellable(Player player, Material material, int quantity) {
        int remaining = quantity;
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack stack = contents[i];
            if (!isSellableStack(stack, material)) continue;
            int take = Math.min(remaining, stack.getAmount());
            stack.setAmount(stack.getAmount() - take);
            remaining -= take;
            contents[i] = stack.getAmount() <= 0 ? null : stack;
        }
        player.getInventory().setStorageContents(contents);
    }

    private boolean isSellableStack(ItemStack stack, Material material) {
        if (stack == null || stack.getType() != material) return false;
        if (plugin.getCustomItemManager().isCustomItem(stack)) return false;
        return !stack.hasItemMeta();
    }

    private static String format(double amount) {
        return amount == Math.floor(amount) ? String.valueOf((long) amount) : String.format("%.2f", amount);
    }

    /** Résultat d'une transaction d'achat/vente. */
    public static final class ShopResult {
        private final boolean success;
        private final String message;
        private final int quantity;
        private final double total;

        private ShopResult(boolean success, String message, int quantity, double total) {
            this.success = success;
            this.message = message;
            this.quantity = quantity;
            this.total = total;
        }

        static ShopResult fail(String message) {
            return new ShopResult(false, message, 0, 0);
        }

        static ShopResult success(int quantity, double total) {
            return new ShopResult(true, null, quantity, total);
        }

        public boolean isSuccess() {
            return success;
        }

        public String getMessage() {
            return message;
        }

        public int getQuantity() {
            return quantity;
        }

        public double getTotal() {
            return total;
        }
    }
}
