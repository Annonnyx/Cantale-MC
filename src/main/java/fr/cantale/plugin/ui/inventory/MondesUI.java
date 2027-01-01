package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.world.ResourceCyclePlanner;
import fr.cantale.plugin.world.WorldCycleRepository;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * GUI 27 slots : Hub, Build, Ressources, Warzone, retour spawn.
 * Clic simple, utilisable Bedrock.
 * Slot 18 : lit spawn. Slot 22 : Fermer (barre BaseUI). Slot 26 : Actualiser.
 */
public class MondesUI extends BaseUI {

    public MondesUI(CantalePlugin plugin, Player player) {
        super(plugin, player, "&8[&6Cantale&8] &7Mondes", 3);
    }

    @Override
    protected void init() {
        fillEmpty();
        setWorldItem(10, Material.COMPASS, "&aHub", WorldTopology.HUB,
                "&7Sanctuaire, spawn, shops", "&7PvP interdit, pas de faim");
        setWorldItem(12, Material.GRASS_BLOCK, "&2Monde Build", WorldTopology.FACTIONS,
                "&7Bases, claims de royaume", "&7PvP pendant les guerres et événements");
        setWorldItem(14, Material.IRON_PICKAXE, "&eMonde Ressources", WorldTopology.RESOURCES,
                "&7Mine, récolte, exploration", "&7PvP interdit, pas de claims",
                resetLore(WorldTopology.RESOURCES, ResourceCyclePlanner.RESOURCE_PERIOD_SECONDS));
        setWorldItem(16, Material.DIAMOND_SWORD, "&cWarzone", WorldTopology.WARZONE,
                "&cPvP permanent · butin au tueur", "&7Minerais rares, aucun claim",
                resetLore(WorldTopology.WARZONE, ResourceCyclePlanner.WARZONE_DEPOSIT_PERIOD_SECONDS));
        setItem(18, Material.RED_BED, "&6Retour spawn", "&7Téléporte au hub");
        addNavigationBar(false, true);
    }

    private void setWorldItem(int slot, Material material, String name, String worldName, String... rules) {
        World world = Bukkit.getWorld(worldName);
        int count = world == null ? 0 : world.getPlayers().size();
        String status = world == null ? "&cMonde indisponible" : "&7Joueurs : &e" + count;
        if (world != null && !WorldTopology.HUB.equals(worldName)) status += " &7· côté &e" + (int) world.getWorldBorder().getSize() + " blocs";
        String[] lore = new String[rules.length + 2];
        lore[0] = status;
        System.arraycopy(rules, 0, lore, 1, rules.length);
        lore[lore.length - 1] = "&eClic pour voyager";
        setItem(slot, material, name, lore);
    }

    private String resetLore(String worldName, long periodSeconds) {
        WorldCycleRepository.Cycle cycle = readCycle(worldName);
        long now = System.currentTimeMillis() / 1000L;
        long remaining = ResourceCyclePlanner.remainingUntilReset(now, cycle.lastResetAt(), periodSeconds);
        return "&7Reset : &e" + ResourceCyclePlanner.formatRemaining(remaining);
    }

    private WorldCycleRepository.Cycle readCycle(String worldName) {
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null) {
                return new WorldCycleRepository.Cycle(0L, 0L);
            }
            return WorldCycleRepository.read(conn, worldName);
        } catch (SQLException e) {
            plugin.getLogger().warning("[Mondes] Lecture du cycle " + worldName + " impossible : " + e.getMessage());
            return new WorldCycleRepository.Cycle(0L, 0L);
        }
    }

    @Override
    protected void handleClick(int slot) {
        switch (slot) {
            case 10 -> travel(WorldTopology.HUB, false);
            case 12 -> travel(WorldTopology.FACTIONS, false);
            case 14 -> travel(WorldTopology.RESOURCES, false);
            case 16 -> travel(WorldTopology.WARZONE, true);
            case 18 -> travel(WorldTopology.HUB, false);
            default -> {
            }
        }
    }

    private void travel(String worldName, boolean warzone) {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            player.sendMessage("§8[§6Cantale§8] §cCe monde n'est pas chargé.");
            return;
        }
        close();
        plugin.getTeleportDelayManager().requestTeleport(player, world.getSpawnLocation(), false, warzone, () ->
                player.sendMessage("§8[§6Cantale§8] §aTéléporté vers §e" + displayName(worldName) + "§a."));
    }

    public static String displayName(String worldName) {
        if (WorldTopology.HUB.equals(worldName)) return "Hub";
        if (WorldTopology.FACTIONS.equals(worldName)) return "Monde Build";
        if (WorldTopology.RESOURCES.equals(worldName)) return "Monde Ressources";
        if (WorldTopology.WARZONE.equals(worldName)) return "Warzone";
        return worldName;
    }
}
