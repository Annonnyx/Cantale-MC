package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.factions.FactionManager;
import fr.cantale.plugin.factions.permissions.FactionPermission;
import fr.cantale.plugin.factions.permissions.FactionPermissionManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Actions claim en clic simple (Bedrock / Java) : TP, unclaim, claim renforcé.
 */
public class ClaimActionUI extends BaseUI {

    private final Faction faction;
    private final Claim claim;
    private final FactionManager factionManager;
    private final FactionPermissionManager permissionManager;

    public ClaimActionUI(CantalePlugin plugin, Player player, Faction faction, Claim claim) {
        super(plugin, player, "§8[§6Cantale§8] §7Claim §e(" + claim.getChunkX() + ", " + claim.getChunkZ() + ")", 3);
        this.faction = faction;
        this.claim = claim;
        this.factionManager = plugin.getFactionManager();
        this.permissionManager = new FactionPermissionManager();
    }

    @Override
    protected void init() {
        fillEmpty();
        setItem(4, claim.isPasdic() ? Material.OBSIDIAN : Material.GRASS_BLOCK,
                "§6§l" + claim.getWorld(),
                "§7Chunk : §e" + claim.getChunkX() + "§7, §e" + claim.getChunkZ(),
                claim.isPasdic() ? "§5Claim renforcé" : "§7Claim normal");
        setItem(11, Material.ENDER_PEARL, "§a§lTéléporter",
                "§7Centre du chunk");
        setItem(13, Material.IRON_SHOVEL, "§c§lUnclaim",
                "§7Libérer ce chunk");
        setItem(15, Material.OBSIDIAN,
                claim.isPasdic() ? "§5§lRetirer le claim renforcé" : "§5§lClaim renforcé",
                "§7Officier+, banque de royaume");
        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        switch (slot) {
            case 11 -> teleport();
            case 13 -> unclaim();
            case 15 -> toggleReinforced();
            default -> {
            }
        }
    }

    private void teleport() {
        World world = Bukkit.getWorld(claim.getWorld());
        if (world == null) {
            player.sendMessage("§cMonde introuvable : " + claim.getWorld());
            return;
        }
        close();
        int x = claim.getChunkX() * 16 + 8;
        int z = claim.getChunkZ() * 16 + 8;
        int y = world.getHighestBlockYAt(x, z) + 1;
        Location dest = new Location(world, x + 0.5, y, z + 0.5);
        plugin.getTeleportDelayManager().requestTeleport(player, dest, false, true, () ->
                player.sendMessage("§8[§6Cantale§8] §aTéléporté au claim §e("
                        + claim.getChunkX() + ", " + claim.getChunkZ() + ")§a."));
    }

    private void unclaim() {
        FactionRankCheck unclaim = can(FactionPermission.REMOVE_CLAIMS);
        if (!unclaim.ok) {
            player.sendMessage("§8[§6Cantale§8] §cVous n'avez pas la permission d'unclaim.");
            return;
        }
        if (factionManager.removeClaim(claim.getWorld(), claim.getChunkX(), claim.getChunkZ())) {
            player.sendMessage("§8[§6Cantale§8] §aChunk §e(" + claim.getChunkX() + ", " + claim.getChunkZ() + ") §aunclaimé !");
            plugin.getUIManager().goBack(player);
        } else {
            player.sendMessage("§8[§6Cantale§8] §cErreur lors de l'unclaim.");
        }
    }

    private void toggleReinforced() {
        if (!can(FactionPermission.PASDIC).ok) {
            player.sendMessage("§8[§6Cantale§8] §cRang insuffisant (Officier requis pour le claim renforcé).");
            return;
        }
        boolean enable = !claim.isPasdic();
        double cost = plugin.getConfigManager().getPasdicCost();
        String message = enable
                ? "Convertir ce chunk en claim renforcé (" + String.format("%.0f", cost) + " Cantox, banque de royaume) ?"
                : "Retirer le claim renforcé de ce chunk (gratuit) ?";
        plugin.getUIManager().getNavigationManager().openUI(player, new ConfirmDialogUI(plugin, player,
                "§5§lclaim renforcé", message, confirmed -> {
                    if (!confirmed) return;
                    applyReinforced(enable, cost);
                }));
    }

    private void applyReinforced(boolean enable, double cost) {
        if (enable && faction.getBalance() < cost) {
            player.sendMessage("§8[§6Cantale§8] §cBanque insuffisante (§e" + String.format("%.0f", cost)
                    + " §cCantox requis).");
            return;
        }
        World world = Bukkit.getWorld(claim.getWorld());
        if (world == null) {
            player.sendMessage("§8[§6Cantale§8] §cMonde introuvable.");
            return;
        }
        world.getChunkAtAsync(claim.getChunkX(), claim.getChunkZ(), false).thenAccept(chunk ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (chunk == null) {
                        player.sendMessage("§8[§6Cantale§8] §cChunk introuvable.");
                        return;
                    }
                    String error = plugin.getPasdicService().setPasdic(claim, enable, chunk);
                    if (error != null) {
                        player.sendMessage("§8[§6Cantale§8] §c" + error);
                        return;
                    }
                    if (enable) {
                        faction.setBalance(faction.getBalance() - cost);
                        factionManager.saveFaction(faction);
                        plugin.getBankManager().logTransaction(faction.getId(), player.getUniqueId(),
                                fr.cantale.plugin.economy.BankManager.ACTION_PASDIC, cost, faction.getBalance(),
                                "claim renforcé " + claim.getChunkX() + "," + claim.getChunkZ());
                    }
                    player.sendMessage(enable
                            ? "§8[§6Cantale§8] §aClaim renforcé activé."
                            : "§8[§6Cantale§8] §aClaim renforcé retiré.");
                    plugin.getUIManager().goBack(player);
                }));
    }

    private FactionRankCheck can(FactionPermission permission) {
        if (faction.isLeader(player.getUniqueId())) {
            return new FactionRankCheck(true);
        }
        var rank = faction.getMemberRank(player.getUniqueId());
        boolean ok = permissionManager.hasPermission(faction.getId(), rank, permission);
        return new FactionRankCheck(ok);
    }

    private record FactionRankCheck(boolean ok) {
    }
}
