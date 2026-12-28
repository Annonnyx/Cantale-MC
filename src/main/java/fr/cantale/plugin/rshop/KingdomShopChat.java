package fr.cantale.plugin.rshop;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class KingdomShopChat implements Listener {

    private final CantalePlugin plugin;
    private final Map<UUID, PendingPrice> pending = new ConcurrentHashMap<>();

    public KingdomShopChat(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    public void awaitPrice(Player player, KingdomShop shop) {
        pending.put(player.getUniqueId(), new PendingPrice(shop.id(), System.currentTimeMillis() + 30_000L));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        PendingPrice wait = pending.get(event.getPlayer().getUniqueId());
        if (wait == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        String message = event.getMessage() == null ? "" : event.getMessage().trim();
        plugin.getServer().getScheduler().runTask(plugin, () -> apply(player, wait, message));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }

    private void apply(Player player, PendingPrice wait, String message) {
        pending.remove(player.getUniqueId());
        if (!player.isOnline()) {
            return;
        }
        if (System.currentTimeMillis() > wait.expiresAt()) {
            player.sendMessage("§8[§6RShop§8] §cSaisie expirée.");
            return;
        }
        if (message.equalsIgnoreCase("annuler") || message.equalsIgnoreCase("cancel")) {
            player.sendMessage("§8[§6RShop§8] §7Prix inchangé.");
            return;
        }
        double price;
        try {
            price = Double.parseDouble(message.replace(',', '.').replace(" ", ""));
        } catch (NumberFormatException e) {
            player.sendMessage("§8[§6RShop§8] §cPrix invalide.");
            return;
        }
        KingdomShop shop = plugin.getKingdomShopManager().list(
                plugin.getFactionManager().getPlayerFaction(player.getUniqueId()) != null
                        ? plugin.getFactionManager().getPlayerFaction(player.getUniqueId()).getId()
                        : -1)
                .stream()
                .filter(s -> s.id() == wait.shopId())
                .findFirst()
                .orElse(null);
        if (shop == null) {
            player.sendMessage("§8[§6RShop§8] §cShop introuvable.");
            return;
        }
        String error = plugin.getKingdomShopManager().setPrice(player, shop, price);
        player.sendMessage(error == null
                ? "§8[§6RShop§8] §aPrix unitaire : §e" + (long) price + " Cantox§a."
                : "§8[§6RShop§8] §c" + error);
    }

    private record PendingPrice(int shopId, long expiresAt) {
    }
}
