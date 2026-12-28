package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionManager;
import fr.cantale.plugin.factions.permissions.FactionPermission;
import fr.cantale.plugin.factions.permissions.FactionPermissionManager;
import fr.cantale.plugin.ui.map.MapSession;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Menu clic simple d'une tuile de carte monde (Bedrock) : TP, claim, unclaim, claim renforcé.
 */
public class WorldMapTileActionUI extends BaseUI {

    private final MapSession session;
    private final int chunkX;
    private final int chunkZ;
    private final int blockX;
    private final int blockZ;
    private final FactionManager factionManager;
    private final FactionPermissionManager permissionManager;

    public WorldMapTileActionUI(CantalePlugin plugin, Player player, MapSession session,
                                int chunkX, int chunkZ, int blockX, int blockZ) {
        super(plugin, player, "§8[§6Carte§8] §7Chunk §e" + chunkX + "§7, §e" + chunkZ, 3);
        this.session = session;
        this.chunkX = chunkX;
        this.chunkZ = chunkZ;
        this.blockX = blockX;
        this.blockZ = blockZ;
        this.factionManager = plugin.getFactionManager();
        this.permissionManager = new FactionPermissionManager();
    }

    @Override
    protected void init() {
        fillEmpty();
        Claim claim = factionManager.getClaimAt(session.world, chunkX, chunkZ);
        setItem(4, Material.MAP, "§6§l" + session.world,
                "§7Chunk : §e" + chunkX + "§7, §e" + chunkZ,
                "§7Blocs : §e" + blockX + "§7, §e" + blockZ);
        setItem(10, Material.ENDER_PEARL, "§a§lTéléporter",
                "§7Centre de la tuile");
        if (claim == null) {
            setItem(12, Material.GRASS_BLOCK, "§a§lClaim",
                    "§7Mêmes règles que /r claim");
        } else {
            Faction own = factionManager.getPlayerFaction(player.getUniqueId());
            if (own != null && claim.getFactionId() == own.getId()) {
                setItem(12, Material.IRON_SHOVEL, "§c§lUnclaim",
                        "§7Libérer ce chunk");
                setItem(14, Material.OBSIDIAN,
                        claim.isPasdic() ? "§5§lRetirer le claim renforcé" : "§5§lClaim renforcé",
                        "§7Officier+");
            } else {
                Faction owner = factionManager.getFaction(claim.getFactionId());
                String name = owner != null ? owner.getName() : "?";
                setItem(12, Material.PAPER, "§7Territoire",
                        "§e" + name);
            }
        }
        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        switch (slot) {
            case 10 -> teleport();
            case 12 -> primary();
            case 14 -> reinforce();
            default -> {
            }
        }
    }

    private void teleport() {
        if (!player.getWorld().getName().equals(session.world)) {
            player.sendMessage("§8[§6Carte§8] §cLa carte montre le monde §e" + session.world
                    + " §c— tu n'y es plus.");
            return;
        }
        close();
        World world = player.getWorld();
        plugin.getTeleportDelayManager().requestTeleport(player,
                new Location(world, blockX + 0.5, 64, blockZ + 0.5), true, true, () -> {
                    if (!player.isOnline()) return false;
                    int y = world.getHighestBlockYAt(blockX, blockZ) + 1;
                    player.teleport(new Location(world, blockX + 0.5, y, blockZ + 0.5,
                            player.getLocation().getYaw(), player.getLocation().getPitch()));
                    player.sendMessage("§8[§6Carte§8] §aTéléporté en §e" + blockX + "§7, §e" + blockZ);
                    return true;
                });
    }

    private void primary() {
        Claim claim = factionManager.getClaimAt(session.world, chunkX, chunkZ);
        if (claim == null) {
            tryClaim();
            return;
        }
        Faction own = factionManager.getPlayerFaction(player.getUniqueId());
        if (own != null && claim.getFactionId() == own.getId()) {
            tryUnclaim();
        }
    }

    private void reinforce() {
        Claim claim = factionManager.getClaimAt(session.world, chunkX, chunkZ);
        Faction faction = factionManager.getPlayerFaction(player.getUniqueId());
        if (claim == null || faction == null || claim.getFactionId() != faction.getId()) return;
        if (!can(faction, FactionPermission.PASDIC)) {
            player.sendMessage("§8[§6Carte§8] §cRang insuffisant (Officier requis pour le claim renforcé).");
            return;
        }
        plugin.getUIManager().getNavigationManager().openUI(player,
                new ClaimActionUI(plugin, player, faction, claim));
    }

    private void tryClaim() {
        Faction faction = factionManager.getPlayerFaction(player.getUniqueId());
        if (faction == null) {
            player.sendMessage("§8[§6Carte§8] §cVous n'êtes pas dans un royaume.");
            return;
        }
        if (!can(faction, FactionPermission.ADD_CLAIMS)) {
            player.sendMessage("§8[§6Carte§8] §cVous n'avez pas la permission de claim.");
            return;
        }
        if (!fr.cantale.plugin.world.WorldRules.claimsAllowed(session.world)) {
            player.sendMessage("§8[§6Carte§8] §cLes claims sont interdits dans ce monde.");
            return;
        }
        if (faction.getClaimCount() >= faction.getMaxClaims()) {
            player.sendMessage("§8[§6Carte§8] §cQuota de claims atteint (§e" + faction.getMaxClaims() + "§c).");
            return;
        }
        if (factionManager.isTooCloseToOtherFaction(session.world, chunkX, chunkZ, faction.getId())) {
            player.sendMessage("§8[§6Carte§8] §cTrop proche d'une autre royaume.");
            return;
        }
        if (!factionManager.isAdjacentToOwnClaimOrFirst(session.world, chunkX, chunkZ, faction.getId())) {
            player.sendMessage("§8[§6Carte§8] §cLe chunk doit toucher un claim de ton royaume (N/S/E/O).");
            return;
        }
        World world = Bukkit.getWorld(session.world);
        if (world == null) return;
        Location center = new Location(world, chunkX * 16 + 8.0, 64, chunkZ * 16 + 8.0);
        if (!plugin.getSpawnProtection().canClaim(center)) {
            player.sendMessage("§8[§6Carte§8] §cCette zone est protégée et ne peut pas être claimée.");
            return;
        }
        if (factionManager.addClaim(faction.getId(), session.world, chunkX, chunkZ)) {
            player.sendMessage("§8[§6Carte§8] §aChunk §e(" + chunkX + ", " + chunkZ + ") §aclaimé !");
            plugin.getUIManager().goBack(player);
        } else {
            player.sendMessage("§8[§6Carte§8] §cImpossible de claimer ce chunk.");
        }
    }

    private void tryUnclaim() {
        Faction faction = factionManager.getPlayerFaction(player.getUniqueId());
        if (faction == null) return;
        if (!can(faction, FactionPermission.REMOVE_CLAIMS)) {
            player.sendMessage("§8[§6Carte§8] §cVous n'avez pas la permission d'unclaim.");
            return;
        }
        if (factionManager.removeClaim(session.world, chunkX, chunkZ)) {
            player.sendMessage("§8[§6Carte§8] §aChunk §e(" + chunkX + ", " + chunkZ + ") §aunclaimé !");
            plugin.getUIManager().goBack(player);
        } else {
            player.sendMessage("§8[§6Carte§8] §cErreur lors de l'unclaim.");
        }
    }

    private boolean can(Faction faction, FactionPermission permission) {
        return permissionManager.hasPermission(faction, player.getUniqueId(), permission);
    }
}
