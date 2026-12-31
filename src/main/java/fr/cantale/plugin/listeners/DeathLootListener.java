package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Claim;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.siege.WarWindow;
import fr.cantale.plugin.world.WorldRules;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/**
 * Applique le loot S1 : keep hub/event, transfert tueur warzone/siège, drop protégé sinon.
 * PC et EC ne droppent jamais.
 */
public final class DeathLootListener implements Listener {

    private final CantalePlugin plugin;
    private final NamespacedKey deathLootKey;
    private final NamespacedKey ownerKey;

    public DeathLootListener(CantalePlugin plugin) {
        this.plugin = plugin;
        this.deathLootKey = new NamespacedKey(plugin, DeathLootProtection.UNTIL_KEY);
        this.ownerKey = new NamespacedKey(plugin, DeathLootProtection.OWNER_KEY);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        if (event.isCancelled()) return;
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        DeathLootRules.Mode mode = decide(victim, killer);
        if (mode == DeathLootRules.Mode.KEEP) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setDroppedExp(0);
            return;
        }
        if (mode == DeathLootRules.Mode.TRANSFER_KILLER && killer != null && killer.isOnline()) {
            List<ItemStack> loot = collectLoot(victim);
            event.setKeepInventory(true);
            event.getDrops().clear();
            clearVictim(victim);
            List<ItemStack> leftover = deliverToKiller(killer, loot);
            dropProtected(victim, leftover);
            killer.sendMessage("§8[§6Cantale§8] §7Butin de §e" + victim.getName() + " §7récupéré.");
            if (plugin.getCasusBelliManager() != null) {
                plugin.getCasusBelliManager().rememberLoot(victim, killer, loot);
            }
        }
    }

    /**
     * Déco combat : le loot suit les règles du lieu, comme une mort.
     */
    public void applyCombatLog(Player victim) {
        if (victim == null || !victim.isOnline()) {
            return;
        }
        Player killer = resolveCombatOpponent(victim);
        DeathLootRules.Mode mode = decide(victim, killer);
        if (mode == DeathLootRules.Mode.KEEP) {
            return;
        }
        List<ItemStack> loot = collectLoot(victim);
        clearVictim(victim);
        if (mode == DeathLootRules.Mode.TRANSFER_KILLER && killer != null && killer.isOnline()) {
            List<ItemStack> leftover = deliverToKiller(killer, loot);
            dropProtected(victim, leftover);
            killer.sendMessage("§8[§6Cantale§8] §7Butin de §e" + victim.getName() + " §7récupéré (déco combat).");
            if (plugin.getCasusBelliManager() != null) {
                plugin.getCasusBelliManager().rememberLoot(victim, killer, loot);
            }
            return;
        }
        dropProtected(victim, loot);
    }

    public DeathLootRules.Mode decide(Player victim, Player killer) {
        boolean pvp = killer != null && !killer.getUniqueId().equals(victim.getUniqueId());
        boolean eventKeep = (plugin.getCombattantManager() != null
                && plugin.getCombattantManager().isCombattant(victim.getUniqueId()))
                || (plugin.getMinigameManager() != null
                && plugin.getMinigameManager().isInEvent(victim.getUniqueId()));
        boolean warClaim = pvp && warKillInBelligerentClaim(victim, killer);
        return DeathLootRules.decide(
                victim.getWorld().getName(), eventKeep, pvp, warClaim, WarWindow.isOpen());
    }

    private Player resolveCombatOpponent(Player victim) {
        if (plugin.getCombatTagManager() == null) {
            return victim.getKiller();
        }
        String name = plugin.getCombatTagManager().getOpponentName(victim.getUniqueId());
        if (name == null) {
            return victim.getKiller();
        }
        return Bukkit.getPlayerExact(name);
    }

    private List<ItemStack> deliverToKiller(Player killer, List<ItemStack> loot) {
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack stack : loot) {
            HashMap<Integer, ItemStack> left = killer.getInventory().addItem(stack);
            remaining.addAll(left.values());
        }
        if (!remaining.isEmpty() && plugin.getPrivateChestService() != null) {
            remaining = plugin.getPrivateChestService().storeItemsInPrivateChest(killer.getUniqueId(), remaining);
        }
        if (!remaining.isEmpty()) {
            List<ItemStack> still = new ArrayList<>();
            for (ItemStack stack : remaining) {
                HashMap<Integer, ItemStack> left = killer.getEnderChest().addItem(stack);
                still.addAll(left.values());
            }
            remaining = still;
        }
        return remaining;
    }

    private void dropProtected(Player victim, List<ItemStack> stacks) {
        if (stacks == null || stacks.isEmpty() || victim.getWorld() == null) {
            return;
        }
        Location loc = victim.getLocation();
        long until = DeathLootProtection.until(System.currentTimeMillis());
        UUID owner = victim.getUniqueId();
        for (ItemStack stack : stacks) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            Item dropped = victim.getWorld().dropItemNaturally(loc, stack);
            dropped.getPersistentDataContainer().set(deathLootKey, PersistentDataType.LONG, until);
            dropped.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
            dropped.setInvulnerable(true);
            dropped.setFireTicks(0);
        }
    }

    private static List<ItemStack> collectLoot(Player victim) {
        List<ItemStack> loot = new ArrayList<>();
        PlayerInventory inv = victim.getInventory();
        addAll(loot, inv.getStorageContents());
        addAll(loot, inv.getArmorContents());
        add(loot, inv.getItemInOffHand());
        return loot;
    }

    private static void clearVictim(Player victim) {
        PlayerInventory inv = victim.getInventory();
        inv.clear();
        inv.setArmorContents(new ItemStack[4]);
        inv.setItemInOffHand(null);
    }

    private static void addAll(List<ItemStack> loot, ItemStack[] stacks) {
        if (stacks == null) {
            return;
        }
        for (ItemStack stack : stacks) {
            add(loot, stack);
        }
    }

    private static void add(List<ItemStack> loot, ItemStack stack) {
        if (stack != null && !stack.getType().isAir() && stack.getAmount() > 0) {
            loot.add(stack.clone());
        }
    }

    private boolean warKillInBelligerentClaim(Player victim, Player killer) {
        if (!WorldRules.claimRulesApply(victim.getWorld().getName())) {
            return false;
        }
        Claim claim = plugin.getFactionManager().getClaimAt(
                victim.getWorld().getName(),
                victim.getLocation().getChunk().getX(),
                victim.getLocation().getChunk().getZ());
        if (claim == null) {
            return false;
        }
        Faction victimFac = plugin.getFactionManager().getPlayerFaction(victim.getUniqueId());
        Faction killerFac = plugin.getFactionManager().getPlayerFaction(killer.getUniqueId());
        if (victimFac == null || killerFac == null || plugin.getDiplomatieManager() == null) {
            return false;
        }
        if (!plugin.getDiplomatieManager().isAtWar(victimFac.getId(), killerFac.getId())) {
            return false;
        }
        int claimFac = claim.getFactionId();
        return claimFac == victimFac.getId() || claimFac == killerFac.getId();
    }
}
