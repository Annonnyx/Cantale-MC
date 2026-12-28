package fr.cantale.plugin.wanted;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.economy.EconomyManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class WantedManager {

    private final CantalePlugin plugin;
    private final WantedDAO wantedDAO;
    private final WantedHunterDAO hunterDAO;
    private final List<Wanted> activeWanted;
    private final Set<UUID> hunters = ConcurrentHashMap.newKeySet();

    public WantedManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.wantedDAO = new WantedDAO(plugin);
        this.hunterDAO = new WantedHunterDAO(plugin);
        this.activeWanted = new CopyOnWriteArrayList<>();
    }

    public void loadWanted() {
        activeWanted.clear();
        activeWanted.addAll(wantedDAO.getActiveWanted());
        hunters.clear();
        hunters.addAll(hunterDAO.allHunters());
    }

    public boolean addWanted(Player issuer, Player target, double reward, String reason) {
        if (!WantedRules.validReward(reward)) {
            issuer.sendMessage("§cPrime minimale : " + (int) WantedRules.MIN_BOUNTY + " Cantox.");
            return false;
        }
        EconomyManager economy = plugin.getEconomyManager();
        if (!economy.hasEnough(issuer.getUniqueId(), reward)) {
            issuer.sendMessage("§cVous n'avez pas assez d'argent pour mettre cette prime.");
            return false;
        }

        economy.removeBalance(issuer.getUniqueId(), reward);

        Wanted wanted = new Wanted(
                0, target.getUniqueId(), target.getName(),
                issuer.getUniqueId(), issuer.getName(),
                reward, System.currentTimeMillis() / 1000, reason, true
        );

        int id = wantedDAO.createWanted(wanted);
        if (id > 0) {
            wanted = new Wanted(id, wanted.getTargetUuid(), wanted.getTargetName(),
                    wanted.getIssuerUuid(), wanted.getIssuerName(),
                    wanted.getReward(), wanted.getIssuedAt(), wanted.getReason(), true);
            activeWanted.add(wanted);
            double total = getTotalBounty(target.getUniqueId());
            Bukkit.broadcastMessage("§8[§cWANTED§8] §e" + target.getName() + " §7est recherché ! Prime: §6" + reward + " Cantox §7(Total: §6" + String.format("%.0f", total) + "§7)");
            announceWantedToDiscord(target.getUniqueId(), target.getName(), total, reward, reason);
            notifyHunters("§8[§cWANTED§8] §eNouvelle prime sur §c" + target.getName()
                    + " §7: §6" + String.format("%.0f", total) + " Cantox");
            return true;
        }
        economy.addBalance(issuer.getUniqueId(), reward);
        return false;
    }

    public boolean addWanted(UUID targetUuid, String targetName, double reward, String reason, UUID issuerUuid) {
        Wanted wanted = new Wanted(
                0, targetUuid, targetName,
                issuerUuid != null ? issuerUuid : UUID.randomUUID(),
                issuerUuid != null ? "Système" : "Système",
                reward, System.currentTimeMillis() / 1000, reason, true
        );

        int id = wantedDAO.createWanted(wanted);
        if (id > 0) {
            wanted = new Wanted(id, wanted.getTargetUuid(), wanted.getTargetName(),
                    wanted.getIssuerUuid(), wanted.getIssuerName(),
                    wanted.getReward(), wanted.getIssuedAt(), wanted.getReason(), true);
            activeWanted.add(wanted);
            double total = getTotalBounty(targetUuid);
            Bukkit.broadcastMessage("§8[§cWANTED§8] §e" + targetName + " §7est recherché (staff) ! Prime: §6"
                    + String.format("%.0f", reward) + " Cantox");
            announceWantedToDiscord(targetUuid, targetName, total, reward, reason);
            notifyHunters("§8[§cWANTED§8] §ePrime système sur §c" + targetName);
            return true;
        }
        return false;
    }

    public void completeWanted(Player hunter, Player target) {
        boolean eventKeep = plugin.getMinigameManager() != null
                && plugin.getMinigameManager().isInEvent(target.getUniqueId());
        if (!WantedRules.payoutAllowed(eventKeep)) {
            hunter.sendMessage("§8[§cWANTED§8] §7Pas de prime pendant un event keep-inventory.");
            return;
        }

        List<Wanted> bounties = activeWanted.stream()
                .filter(w -> w.getTargetUuid().equals(target.getUniqueId()) && w.isActive())
                .toList();

        if (bounties.isEmpty()) return;

        double totalReward = 0;
        for (Wanted w : bounties) {
            wantedDAO.completeWanted(w.getId());
            w.setActive(false);
            activeWanted.remove(w);
            totalReward += w.getReward();
        }

        plugin.getEconomyManager().addBalance(hunter.getUniqueId(), totalReward);
        Bukkit.broadcastMessage("§8[§cWANTED§8] §e" + hunter.getName() + " §7a capturé §e" + target.getName() + " §7et gagné §6" + String.format("%.0f", totalReward) + " Cantox§7!");
        if (plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().wanted("Prime prise",
                    "**" + hunter.getName() + "** a capturé **" + target.getName()
                            + "** pour " + String.format("%.0f", totalReward) + " Cantox.");
        }
        var faction = plugin.getFactionManager().getPlayerFaction(hunter.getUniqueId());
        if (faction != null && plugin.getKingdomRankingManager() != null) {
            plugin.getKingdomRankingManager().addPvp(faction.getId(), 5);
        }
    }

    public boolean joinHunter(Player player) {
        if (!hunterDAO.join(player.getUniqueId())) {
            return false;
        }
        hunters.add(player.getUniqueId());
        return true;
    }

    public boolean leaveHunter(Player player) {
        hunters.remove(player.getUniqueId());
        return hunterDAO.leave(player.getUniqueId());
    }

    public boolean isHunter(UUID uuid) {
        return hunters.contains(uuid);
    }

    public Set<UUID> hunters() {
        return Set.copyOf(hunters);
    }

    public Wanted getWanted(UUID targetUuid) {
        for (Wanted w : activeWanted) {
            if (w.getTargetUuid().equals(targetUuid) && w.isActive()) {
                return w;
            }
        }
        return null;
    }

    public boolean isWanted(UUID targetUuid) {
        return getWanted(targetUuid) != null;
    }

    public List<Wanted> getActiveWantedList() {
        return List.copyOf(activeWanted);
    }

    public double getTotalBounty(UUID targetUuid) {
        double total = 0;
        for (Wanted w : activeWanted) {
            if (w.getTargetUuid().equals(targetUuid) && w.isActive()) {
                total += w.getReward();
            }
        }
        return total;
    }

    public int getWantedTier(UUID targetUuid) {
        double total = getTotalBounty(targetUuid);
        if (total >= 5_000_000) return 4;
        if (total >= 1_000_000) return 3;
        if (total >= 100_000) return 2;
        return 1;
    }

    public String getTierLabel(int tier) {
        return switch (tier) {
            case 4 -> "🔴 NIVEAU 4 (5M+)";
            case 3 -> "🟠 NIVEAU 3 (1M+)";
            case 2 -> "🟡 NIVEAU 2 (100K+)";
            default -> "🟢 NIVEAU 1";
        };
    }

    private void announceWantedToDiscord(UUID targetUuid, String targetName, double total, double reward, String reason) {
        if (plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().wanted("Nouvelle prime",
                    "**Cible:** " + targetName + "\n**Prime ajoutée:** " + String.format("%.0f", reward)
                            + " Cantox\n**Total:** " + String.format("%.0f", total)
                            + " Cantox\n**Raison:** " + reason);
            return;
        }
        if (plugin.getDiscordBot() == null || !plugin.getDiscordBot().isConnected()) return;
        long ch = plugin.getDiscordBot().getConfig().getMcDeathsChannelId();
        if (ch == 0L) return;

        int tier = getWantedTier(targetUuid);
        if (tier == 1) return;

        String tierLabel = getTierLabel(tier);
        String desc = "**Cible:** " + targetName + "\n**Prime ajoutée:** " + String.format("%.0f", reward) + " Cantox\n**Total:** " + String.format("%.0f", total) + " Cantox\n**Raison:** " + reason + "\n**Palier:** " + tierLabel;

        long pingRoleId = plugin.getDiscordBot().getConfig().getWantedPingRoleId();
        String content = pingRoleId > 0 ? "<@&" + pingRoleId + "> **Nouvelle prime Wanted !**" : null;

        plugin.getDiscordBot().sendEmbedToChannel(ch, java.awt.Color.RED, "🎯 Nouvelle Prime", desc, content);
    }

    private void notifyHunters(String message) {
        for (UUID uuid : hunters) {
            Player hunter = Bukkit.getPlayer(uuid);
            if (hunter != null && hunter.isOnline()) {
                hunter.sendMessage(message);
            }
        }
    }

    /**
     * Retire toutes les primes actives d'un joueur. La raison est optionnelle
     * (utilisée uniquement pour le message broadcast).
     */
    public boolean removeWanted(Player target, String reason) {
        List<Wanted> toRemove = activeWanted.stream()
                .filter(w -> w.getTargetUuid().equals(target.getUniqueId()) && w.isActive())
                .toList();

        if (toRemove.isEmpty()) {
            return false;
        }

        double totalRefund = 0;
        for (Wanted w : toRemove) {
            wantedDAO.completeWanted(w.getId());
            w.setActive(false);
            activeWanted.remove(w);
            totalRefund += w.getReward();
        }

        for (Wanted w : toRemove) {
            plugin.getEconomyManager().addBalance(w.getIssuerUuid(), w.getReward());
        }
        String suffix = reason != null && !reason.isBlank() ? " §7(§e" + reason + "§7)" : "";
        Bukkit.broadcastMessage("§8[§cWANTED§8] §e" + target.getName() + " §7n'est plus recherché" + suffix + " §7— §6" + String.format("%.0f", totalRefund) + " Cantox §7remboursés");
        return true;
    }
}
