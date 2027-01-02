package fr.cantale.plugin.events;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.combattant.FighterState;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.custom.CantalameManager;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import fr.cantale.plugin.teleport.Warp;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Moteur mini-jeux S1 : planning, join, spectate, leave, keep inventory, Cantalame interdite.
 */
public final class MinigameManager {

    public enum Loadout {
        KIT, VIDE, PERSONNEL;
        public static Loadout parse(String value) {
            for (var option:values()) if (option.name().equalsIgnoreCase(value)) return option;
            return null;
        }
    }

    private final NamespacedKey receipt = new NamespacedKey("cantale","minigame_v1");
    private final CantalePlugin plugin;
    private final CantalameManager cantalame;
    private final Map<UUID, Long> lastMove = new ConcurrentHashMap<>();
    private MinigameSession session;
    private BossBar bossBar;
    private BukkitTask tickTask;
    private BukkitTask scheduleTask;
    private String lastAutoKey = "";

    public MinigameManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.cantalame = new CantalameManager(plugin);
    }

    public void start() {
        tickTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
        scheduleTask = Bukkit.getScheduler().runTaskTimer(plugin, this::autoSchedule, 20L * 30, 20L * 30);
    }

    public void stop() {
        if (tickTask != null) {
            tickTask.cancel();
        }
        if (scheduleTask != null) {
            scheduleTask.cancel();
        }
        if (session != null) {
            end("arrêt serveur");
        }
    }

    public boolean isActive() {
        return session != null && session.running;
    }

    public boolean isParticipant(UUID uuid) {
        return session != null && session.players.contains(uuid);
    }

    public boolean isInEvent(UUID uuid) {
        return session != null && session.contains(uuid);
    }

    public MinigameType currentType() {
        return session == null ? null : session.type;
    }

    public synchronized String startEvent(MinigameType type, boolean tournament, String actor) {
        return startEvent(type, tournament, actor, null);
    }

    public Location respawn(UUID id) {
        if (!isParticipant(id) || session.spawn == null) return null;
        Location point = session.spawn.getLocation();
        return point.isWorldLoaded() ? point : null;
    }

    public boolean usesSpawn(int id) {
        return isActive() && session.spawn != null && session.spawn.getId() == id;
    }

    public synchronized String startEvent(MinigameType type, boolean tournament, String actor, Warp spawn) {
        return startEvent(type,tournament,actor,spawn,Loadout.PERSONNEL);
    }

    public synchronized String startEvent(MinigameType type, boolean tournament, String actor, Warp spawn, Loadout loadout) {
        if (loadout==null) return "Équipement inconnu.";
        if (spawn != null && (!spawn.isEvent() || !spawn.isActive() || !spawn.getLocation().isWorldLoaded()))
            return "Point d’événement fermé ou indisponible.";
        if (type == null) {
            return "Type d'event inconnu.";
        }
        if (isActive()) {
            return "Un event est déjà en cours.";
        }
        session = new MinigameSession(type, tournament, System.currentTimeMillis() / 1000L);
        session.spawn = spawn;
        session.loadout = loadout;
        bossBar = Bukkit.createBossBar("§6" + type.french(), BarColor.YELLOW, BarStyle.SOLID);
        String announce = "§8[§6Events§8] §e" + type.french()
                + (tournament ? " §7(tournoi)" : "")
                + " §aouvert ! §7/events join · /events spectate · /events leave";
        announce(announce+" §7· équipement "+loadout.name().toLowerCase(java.util.Locale.ROOT));
        if (plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().events(tournament ? "Tournoi" : "Mini-jeu",
                    type.french() + " ouvert. `/events join` en jeu.");
        }
        plugin.getLogger().info("[Events] " + actor + " a lancé " + type);
        if (type == MinigameType.KOTH && plugin.getKothController() != null) {
            plugin.getKothController().setEventActive(true);
        }
        return null;
    }

    public synchronized String join(Player player) {
        if (!isActive()) {
            return "Aucun event en cours. Consulte /events.";
        }
        if (session.contains(player.getUniqueId())) {
            return "Tu es déjà dans l'event.";
        }
        if ((plugin.getCombatTagManager() != null && plugin.getCombatTagManager().isInCombat(player))
                || (plugin.getCombattantManager() != null && plugin.getCombattantManager().isCombattant(player.getUniqueId())))
            return "Impossible de rejoindre en combat ou en mode combattant.";
        plugin.getTeleportDelayManager().cancelPending(player);
        if (!snapshot(player)) return "Vide ton curseur et termine toute ouverture avant de rejoindre.";
        session.players.add(player.getUniqueId());
        session.lastMove.put(player.getUniqueId(), System.currentTimeMillis() / 1000L);
        session.scores.put(player.getUniqueId(), 0);
        if (session.loadout==Loadout.PERSONNEL) confiscateCantalame(player);
        else {
            var inv=player.getInventory();
            inv.clear();
            if(session.loadout==Loadout.KIT){
                inv.setItem(8,new ItemStack(Material.COOKED_BEEF,16));
                if(session.type!=MinigameType.PARKOUR && session.type!=MinigameType.DROPPER){
                    inv.setItem(0,new ItemStack(Material.IRON_SWORD));
                    inv.setChestplate(new ItemStack(Material.IRON_CHESTPLATE));
                    inv.setLeggings(new ItemStack(Material.IRON_LEGGINGS));
                    inv.setBoots(new ItemStack(Material.IRON_BOOTS));
                }
                inv.setHeldItemSlot(0);
            }
        }
        player.setGameMode(GameMode.SURVIVAL);
        if (!teleportToArena(player)) {
            restore(player);
            return "Téléportation refusée. Inscription annulée.";
        }
        if (bossBar != null) {
            bossBar.addPlayer(player);
        }
        player.sendMessage("§8[§6Events§8] §aTu as rejoint §e" + session.type.french() + "§a. Keep inventory, Cantalame interdite.");
        return null;
    }

    public synchronized String spectate(Player player) {
        if (!isActive()) {
            return "Aucun event en cours.";
        }
        if (session.contains(player.getUniqueId())) {
            return "Tu es déjà dans l'event.";
        }
        if ((plugin.getCombatTagManager() != null && plugin.getCombatTagManager().isInCombat(player))
                || (plugin.getCombattantManager() != null && plugin.getCombattantManager().isCombattant(player.getUniqueId())))
            return "Impossible de rejoindre en combat ou en mode combattant.";
        plugin.getTeleportDelayManager().cancelPending(player);
        if (!snapshot(player)) return "Vide ton curseur et termine toute ouverture avant de rejoindre.";
        session.spectators.add(player.getUniqueId());
        player.getInventory().clear();
        player.setGameMode(GameMode.SPECTATOR);
        if (!teleportToArena(player)) {
            restore(player);
            return "Téléportation refusée. Inscription annulée.";
        }
        if (bossBar != null) {
            bossBar.addPlayer(player);
        }
        player.sendMessage("§8[§6Events§8] §7Mode spectateur.");
        return null;
    }

    public synchronized String leave(Player player) {
        if (session == null || !session.contains(player.getUniqueId())) {
            return "Tu n'es pas dans un event.";
        }
        restore(player);
        return null;
    }

    public synchronized void end(String reason) {
        if (session == null) {
            return;
        }
        MinigameSession ending = session;
        session = null;
        if (ending.type == MinigameType.KOTH && plugin.getKothController() != null) {
            plugin.getKothController().setEventActive(false);
        }
        for (UUID uuid : new ArrayList<>(ending.players)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                recover(player);
            }
        }
        for (UUID uuid : new ArrayList<>(ending.spectators)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                recover(player);
            }
        }
        reward(ending);
        if (bossBar != null) {
            bossBar.removeAll();
            bossBar = null;
        }
        announce("§8[§6Events§8] §7Fin de §e" + ending.type.french()
                + " §7(" + reason + ").");
        if (plugin.getDiscordRelay() != null) {
            plugin.getDiscordRelay().events("Event terminé", ending.type.french() + " — " + reason);
        }
    }

    public void noteMove(Player player) {
        lastMove.put(player.getUniqueId(), System.currentTimeMillis() / 1000L);
        if (session != null) {
            session.lastMove.put(player.getUniqueId(), System.currentTimeMillis() / 1000L);
        }
    }

    public void addScore(UUID uuid, int amount) {
        if (session != null && session.players.contains(uuid)) {
            session.scores.merge(uuid, amount, Integer::sum);
        }
    }

    public String statusLine() {
        if (!isActive()) {
            return "Aucun event en cours. Soirs 20h30–22h30 Paris (mer/ven/dim) ; tournois week-end.";
        }
        long elapsed = System.currentTimeMillis() / 1000L - session.startedAt;
        long remain = Math.max(0, session.durationSeconds - elapsed);
        return session.type.french() + " · " + session.loadout + (session.spawn == null ? "" : " · " + session.spawn.getName()) + " — " + session.players.size() + " joueur(s), "
                + remain + " s restantes. /events join|spectate|leave";
    }

    private void tick() {
        if (!isActive()) {
            return;
        }
        long now = System.currentTimeMillis() / 1000L;
        long elapsed = now - session.startedAt;
        if (bossBar != null) {
            double progress = Math.max(0, Math.min(1, 1.0 - (elapsed / (double) session.durationSeconds)));
            bossBar.setProgress(progress);
            bossBar.setTitle("§6" + session.type.french() + " §7" + Math.max(0, session.durationSeconds - elapsed) + "s");
        }
        if (elapsed >= session.durationSeconds) {
            end("temps écoulé");
            return;
        }
        for (UUID uuid : List.copyOf(session.players)) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                continue;
            }
            confiscateCantalame(player);
            Long moved = session.lastMove.getOrDefault(uuid, session.startedAt);
            if (MinigameRules.afk(moved, now)) {
                player.sendMessage("§8[§6Events§8] §cAFK : tu es retiré de l'event.");
                restore(player);
            }
        }
    }

    private void autoSchedule() {
        if (isActive()) {
            return;
        }
        ZonedDateTime paris = ZonedDateTime.now(fr.cantale.plugin.siege.WarWindow.PARIS);
        String key = paris.toLocalDate() + "-" + paris.getHour() + "-" + paris.getMinute();
        if (key.equals(lastAutoKey)) {
            return;
        }
        if (MinigameRules.eveningWindow(paris) && MinigameRules.scheduledEveningDay(paris.getDayOfWeek())
                && paris.getMinute() >= 30 && paris.getMinute() < 32 && paris.getHour() == 20) {
            lastAutoKey = key;
            MinigameType type = switch (paris.getDayOfWeek()) {
                case WEDNESDAY -> MinigameType.ARENA;
                case FRIDAY -> MinigameType.PARKOUR;
                default -> MinigameType.KOTH;
            };
            startEvent(type, false, "planning");
        }
        if (MinigameRules.weekendTournamentDay(paris.getDayOfWeek())
                && paris.getHour() == 15 && paris.getMinute() < 2) {
            lastAutoKey = key;
            MinigameType type = paris.getDayOfWeek() == java.time.DayOfWeek.SATURDAY
                    ? MinigameType.ARENA : MinigameType.MANHUNT;
            startEvent(type, true, "tournoi");
        }
    }

    private void announce(String message) {
        for (var player:Bukkit.getOnlinePlayers()) {
            var bridge=plugin.getClientMapBridge();
            if(bridge==null || !bridge.eventNotice(player,message)) player.sendMessage(message);
        }
    }

    public int score(UUID id){ return session==null?0:session.scores.getOrDefault(id,0); }

    private boolean snapshot(Player player) {
        if(player.isDead() || !player.getItemOnCursor().isEmpty() || player.getPersistentDataContainer().has(receipt)
                || plugin.getCrateManager()!=null && plugin.getCrateManager().isOpening(player)) return false;
        player.closeInventory();
        if(!player.getItemOnCursor().isEmpty()) return false;
        FighterState.save(player,receipt);
        FighterState.cleanse(player);
        return true;
    }

    private void restore(Player player) {
        if (session != null) {
            session.players.remove(player.getUniqueId());
            session.spectators.remove(player.getUniqueId());
            session.scores.remove(player.getUniqueId());
            session.lastMove.remove(player.getUniqueId());
        }
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
        recover(player);
    }

    public void recover(Player player) {
        if (player.isDead() || isInEvent(player.getUniqueId()) || !player.getPersistentDataContainer().has(receipt)) return;
        try {
            Location back=FighterState.restore(player,receipt);
            if(!player.teleport(back)) player.sendMessage("§cRetour impossible. Utilise /spawn.");
            player.saveData();
            player.sendMessage("§6Événement · §fÉquipement et expérience restaurés.");
        } catch(RuntimeException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,"Restauration de "+player.getUniqueId(),e);
            player.kickPlayer("Restauration impossible. Contacte l’équipe avant de rejouer.");
        }
    }

    private void confiscateCantalame(Player player) {
        if (!MinigameRules.cantalameForbidden() || session == null) {
            return;
        }
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (cantalame.isCantalame(stack)) {
                player.getInventory().setItem(i, null);
                player.sendMessage("§8[§6Events§8] §cCantalame retirée pour la durée de l'event.");
            }
        }
        ItemStack off = player.getInventory().getItemInOffHand();
        if (cantalame.isCantalame(off)) {
            player.getInventory().setItemInOffHand(null);
        }
    }

    private boolean teleportToArena(Player player) {
        if (session.spawn != null) {
            Location location = session.spawn.getLocation();
            return location.isWorldLoaded() && player.teleport(location);
        }
        World world = Bukkit.getWorld(WorldTopology.WARZONE);
        if (world == null) {
            world = player.getWorld();
        }
        Location spawn = world.getSpawnLocation().clone().add(0.5, 0, 0.5);
        return player.teleport(spawn);
    }

    private void reward(MinigameSession ending) {
        List<Map.Entry<UUID, Integer>> ranking = new ArrayList<>(ending.scores.entrySet());
        ranking.sort(Comparator.<Map.Entry<UUID, Integer>>comparingInt(Map.Entry::getValue).reversed());
        int place = 0;
        for (Map.Entry<UUID, Integer> entry : ranking) {
            Player player = Bukkit.getPlayer(entry.getKey());
            place++;
            double cantox = MinigameRules.REWARD_CANTOX / place;
            plugin.getEconomyManager().addBalance(entry.getKey(), cantox);
            Faction faction = plugin.getFactionManager().getPlayerFaction(entry.getKey());
            if (faction != null && plugin.getKingdomRankingManager() != null) {
                plugin.getKingdomRankingManager().addEvents(faction.getId(),
                        MinigameRules.EVENTS_POINTS / place);
            }
            if (plugin.getCrateManager() != null && place == 1) {
                var key=plugin.getCrateManager().createCrateItem(CrateType.RARE);
                if(player==null) fr.cantale.plugin.crate.RewardReserve.queue(plugin,entry.getKey(),"Mini-jeu",key);
                else fr.cantale.plugin.crate.RewardReserve.give(plugin,player,"Mini-jeu",List.of(key));
            }
            if(player!=null) player.sendMessage("§8[§6Events§8] §aRécompense : §6" + String.format("%.0f", cantox)
                    + " Cantox §7+ points Events.");
            if (place >= 3) {
                break;
            }
        }
    }

}
