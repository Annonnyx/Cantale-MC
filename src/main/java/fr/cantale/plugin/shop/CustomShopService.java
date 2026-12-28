package fr.cantale.plugin.shop;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.custom.CustomItemManager;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.prestige.PrestigeRules;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Map;

public final class CustomShopService {

    private final CantalePlugin plugin;
    private final CustomItemManager items = new CustomItemManager();

    public CustomShopService(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public String buy(Player player, CustomShopCatalog.Entry entry) {
        if (player == null || entry == null) {
            return "Article introuvable.";
        }
        return switch (entry.kind()) {
            case EXTRA_HOME -> buyExtraHome(player, entry);
            case CUSTOM_ITEM, CRATE -> buyPersonalItem(player, entry);
            case EXTRA_KINGDOM_HOME, EXTRA_RW, EXTRA_RSHOP -> buyKingdomSlot(player, entry);
        };
    }

    private String buyExtraHome(Player player, CustomShopCatalog.Entry entry) {
        int points = plugin.getPrestigeManager() == null ? 0
                : plugin.getPrestigeManager().getPlayerPoints(player.getUniqueId());
        if (!CustomShopRules.canBuyPersonalHomeSlot(PrestigeRules.playerPrestigeMax(points))) {
            return "Il faut le prestige joueur max pour acheter un slot de home.";
        }
        if (plugin.getEconomyManager() == null
                || !plugin.getEconomyManager().withdraw(player, entry.price())) {
            return "Il faut " + entry.price() + " Cantox.";
        }
        if (plugin.getHomeManager() == null || !plugin.getHomeManager().addExtraHomeSlot(player.getUniqueId())) {
            plugin.getEconomyManager().deposit(player, entry.price());
            return "Impossible d'ajouter le slot.";
        }
        return null;
    }

    private String buyPersonalItem(Player player, CustomShopCatalog.Entry entry) {
        if (plugin.getCouronnesManager() == null
                || !plugin.getCouronnesManager().withdraw(player.getUniqueId(), entry.price())) {
            return "Il faut " + entry.price() + " Couronnes.";
        }
        ItemStack stack;
        if (entry.kind() == CustomShopCatalog.Kind.CRATE) {
            if (plugin.getCrateManager() == null || entry.crateType() == null) {
                plugin.getCouronnesManager().deposit(player.getUniqueId(), entry.price());
                return "Caisse indisponible.";
            }
            stack = plugin.getCrateManager().createCrateItem(entry.crateType());
        } else {
            stack = items.createCustomItem(entry.customType());
        }
        if (stack == null) {
            plugin.getCouronnesManager().deposit(player.getUniqueId(), entry.price());
            return "Article indisponible.";
        }
        giveOrDrop(player, stack);
        return null;
    }

    private String buyKingdomSlot(Player player, CustomShopCatalog.Entry entry) {
        Faction faction = plugin.getFactionManager() == null ? null
                : plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            return "Vous n'êtes pas dans un royaume.";
        }
        boolean officer = faction.isOfficier(player.getUniqueId())
                || player.hasPermission("cantale.admin");
        if (!CustomShopRules.canBuyKingdomSlot(officer, PrestigeRules.kingdomPrestigeMax(faction.getPrestige()))) {
            return "Officier ou supérieur, et prestige royaume max requis.";
        }
        if (plugin.getBankManager() == null
                || plugin.getBankManager().getBalance(faction.getId()) < entry.price()) {
            return "La banque du royaume n'a pas " + entry.price() + " Cantox.";
        }
        if (!plugin.getBankManager().debitSink(faction.getId(), entry.price(),
                "SHOP_SLOT", "Achat " + entry.name())) {
            return "Débit de la banque impossible.";
        }
        if (!incrementKingdomSlot(faction, entry.kind())) {
            plugin.getBankManager().creditSinkRefund(faction.getId(), entry.price(),
                    "SHOP_SLOT", "Remboursement " + entry.name());
            return "Impossible d'ajouter le slot.";
        }
        return null;
    }

    private boolean incrementKingdomSlot(Faction faction, CustomShopCatalog.Kind kind) {
        String column = switch (kind) {
            case EXTRA_KINGDOM_HOME -> "extra_homes";
            case EXTRA_RW -> "extra_warps";
            case EXTRA_RSHOP -> "extra_rshops";
            default -> null;
        };
        if (column == null) {
            return false;
        }
        String sql = "UPDATE factions SET " + column + " = " + column + " + 1 WHERE id = ?";
        try (Connection conn = plugin.getDatabaseManager().getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, faction.getId());
            if (stmt.executeUpdate() != 1) {
                return false;
            }
        } catch (SQLException e) {
            plugin.getLogger().warning("[Shop] slot royaume : " + e.getMessage());
            return false;
        }
        switch (kind) {
            case EXTRA_KINGDOM_HOME -> faction.setExtraHomes(faction.getExtraHomes() + 1);
            case EXTRA_RW -> faction.setExtraWarps(faction.getExtraWarps() + 1);
            case EXTRA_RSHOP -> faction.setExtraRshops(faction.getExtraRshops() + 1);
            default -> {
            }
        }
        return true;
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (stack == null) {
            return;
        }
        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
    }
}
