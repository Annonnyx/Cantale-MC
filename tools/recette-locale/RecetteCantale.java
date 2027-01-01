package fr.cantale.recette;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.custom.*;
import fr.cantale.plugin.rank.PlayerRank;
import org.bukkit.NamespacedKey;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import net.kyori.adventure.text.Component;

/** Module local distinct du plugin Cantale. Aucun transfert, dépôt, écriture en base ou événement de mort. */
public final class RecetteCantale extends JavaPlugin {
    private static final List<String> OPTIONS = List.of("4", "24", "74", "99", "100", "tout");
    private CantalePlugin cantale;

    @Override public void onEnable() {
        try {
            Path expected = Path.of(System.getProperty("user.home"), "Documents", "Skydive", "Cantale-test");
            if (!Path.of(".").toRealPath().equals(expected.toRealPath())
                    || !"127.0.0.1".equals(getServer().getIp()) || getServer().getPort() != 25565)
                throw new IllegalStateException("Instance différente de Cantale-test");
            cantale = JavaPlugin.getPlugin(CantalePlugin.class);
        } catch (Exception ex) {
            getLogger().warning("Module de recette désactivé hors de Cantale-test.");
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private boolean allowed(CommandSender sender) {
        if (cantale == null || !(sender instanceof Player p) || !p.isOp() || !p.hasPermission("recette.cantalame")) return false;
        PlayerRank rank = cantale.getRankManager().getRank(p);
        return rank == PlayerRank.ADMIN || rank == PlayerRank.OWNER;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command c, String label, String[] args) {
        if (!allowed(sender) || args.length != 1) return List.of();
        return OPTIONS.stream().filter(s -> s.startsWith(args[0])).toList();
    }

    @Override public boolean onCommand(CommandSender sender, Command c, String label, String[] args) {
        if (!allowed(sender)) { sender.sendMessage("Réservé aux administrateurs OP du banc local."); return true; }
        if (args.length != 1 || !OPTIONS.contains(args[0])) return false;
        Player player = (Player) sender;
        var held = player.getInventory().getItemInMainHand();
        if (new CustomItemManager().getCustomItemType(held) != CustomItemType.CANTALAME
                || !new CantalameManager(cantale).isCantalame(held)) {
            player.sendMessage("§eTiens une Cantalame Cantale en main principale.");
            return true;
        }
        player.sendMessage("§6Simulation sur copie · survole les deux états. Aucun combat ni gain.");
        var original = held.clone();
        for (String step : OPTIONS.subList(0, OPTIONS.size() - 1)) {
            if (!args[0].equals("tout") && !step.equals(args[0])) continue;
            var pair = simulate(cantale, held, Integer.parseInt(step));
            player.sendMessage(Component.text(pair.from() + " avant").hoverEvent(pair.before().asHoverEvent())
                    .append(Component.text("  ->  " + pair.to() + " après").hoverEvent(pair.after().asHoverEvent()))
                    .append(Component.text(" · Tranchant " + pair.before().getEnchantmentLevel(Enchantment.SHARPNESS)
                            + " -> " + pair.after().getEnchantmentLevel(Enchantment.SHARPNESS)
                            + (pair.kept() ? " · enchantements conservés" : " · perte détectée"))));
        }
        player.sendMessage(original.equals(player.getInventory().getItemInMainHand())
                ? "§aOriginal inchangé." : "§cL’objet en main a changé.");
        return true;
    }

    public record Pair(int from, int to, ItemStack before, ItemStack after, boolean kept) {}

    public static Pair simulate(CantalePlugin plugin, ItemStack held, int step) {
        CantalameManager manager = new CantalameManager(plugin);
        if (!manager.isCantalame(held) || step < 0 || step > 100) throw new IllegalArgumentException();
        ItemStack before = held.clone();
        // Reconstituer uniquement les enchantements de palier, en conservant les attributs hors progression.
        before.editMeta(meta -> {
            for (var enchantment : List.copyOf(meta.getEnchants().keySet()))
                if (CantalameManager.effectsAt(100).containsKey(enchantment.getKey().getKey()))
                    meta.removeEnchant(enchantment);
            var tags = meta.getPersistentDataContainer();
            tags.set(new NamespacedKey(plugin, "cantalame_kills"), PersistentDataType.INTEGER, step);
            tags.remove(new NamespacedKey(plugin, "cantalame_daily"));
        });
        manager.applyUpgrades(before, step);
        ItemStack after = before.clone();
        manager.addKill(after, new UUID(0, 1), LocalDate.of(2026, 1, 1));
        boolean kept = before.getEnchantments().entrySet().stream()
                .allMatch(e -> after.getEnchantmentLevel(e.getKey()) >= e.getValue());
        return new Pair(manager.getKillCount(before), manager.getKillCount(after), before, after, kept);
    }
}
