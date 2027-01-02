package fr.cantale.plugin.quests;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.crate.CrateType;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.spawners.SpawnerManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public class QuestEngine {

    private final CantalePlugin plugin;
    private final QuestConfig config;
    private final QuestDAO dao;
    private final SeasonManager seasons;

    private final Map<String, List<GeneratedQuest>> pools = new ConcurrentHashMap<>();
    private final Map<UUID, Map<QuestPeriod, String>> accepted = new ConcurrentHashMap<>();
    private final Map<String, Integer> amounts = new ConcurrentHashMap<>();
    private final Set<UUID> loadedPlayers = ConcurrentHashMap.newKeySet();
    private final Set<String> abandoned = ConcurrentHashMap.newKeySet();
    private final Set<String> completed = ConcurrentHashMap.newKeySet();
    private final Set<String> setClaimed = ConcurrentHashMap.newKeySet();
    private final Map<String, Integer> winners = new ConcurrentHashMap<>();
    private final Map<String, Map<UUID, Integer>> contributions = new ConcurrentHashMap<>();
    private final Set<String> dirty = ConcurrentHashMap.newKeySet();

    public QuestEngine(CantalePlugin plugin, QuestConfig config, QuestDAO dao, SeasonManager seasons) {
        this.plugin = plugin;
        this.config = config;
        this.dao = dao;
        this.seasons = seasons;
    }

    public QuestConfig config() { return config; }
    public SeasonManager seasons() { return seasons; }

    public void start() {
        seasons.loadOrStart();
        winners.putAll(dao.loadWinners());
        for (QuestDAO.ProgressRow row : dao.loadProgress("f:").orElse(List.of())) {
            amounts.put(row.ownerId() + "|" + row.instanceId(), row.amount());
            if (row.completed()) completed.add(row.ownerId() + "|" + row.instanceId());
        }
        for (QuestPeriod period : QuestPeriod.values()) {
            ensurePool(QuestScope.SOLO, period);
            ensurePool(QuestScope.FACTION, period);
        }
        for (QuestPeriod period : QuestPeriod.values()) {
            for (GeneratedQuest q : pool(QuestScope.FACTION, period)) {
                contributions.computeIfAbsent(q.id(), id -> new ConcurrentHashMap<>())
                        .putAll(dao.loadContributions(q.id()));
            }
        }
        Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::flush, 20L * 10, 20L * 10);
        Bukkit.getScheduler().runTaskTimer(plugin, this::refreshPools, 20L * 60, 20L * 60);
        plugin.getLogger().info("[Quêtes] Moteur démarré.");
    }

    public void stop() {
        flush();
    }

    public List<GeneratedQuest> pool(QuestScope scope, QuestPeriod period) {
        return pools.getOrDefault(poolId(scope, period), List.of());
    }

    public GeneratedQuest byId(String instanceId) {
        for (List<GeneratedQuest> list : pools.values()) {
            for (GeneratedQuest q : list) {
                if (q.id().equals(instanceId)) return q;
            }
        }
        return null;
    }

    public String acceptedId(UUID uuid, QuestPeriod period) {
        Map<QuestPeriod, String> map = accepted.get(uuid);
        return map == null ? null : map.get(period);
    }

    public int progress(String ownerId, String instanceId) {
        return amounts.getOrDefault(ownerKey(ownerId, instanceId), 0);
    }

    public boolean isCompleted(String ownerId, String instanceId) {
        return completed.contains(ownerKey(ownerId, instanceId));
    }

    public Integer winner(String instanceId) {
        return winners.get(instanceId);
    }

    public Map<UUID, Integer> contributions(String instanceId) {
        return contributions.getOrDefault(instanceId, Map.of());
    }

    public List<GeneratedQuest> available(UUID uuid, QuestPeriod period) {
        return pool(QuestScope.SOLO, period).stream()
                .filter(q -> !abandoned.contains(ownerKey(uuid.toString(), q.id()))).toList();
    }

    public boolean abandonSolo(Player player, String id) {
        UUID uuid = player.getUniqueId();
        GeneratedQuest q = byId(id);
        if (q == null || q.scope() != QuestScope.SOLO || !id.equals(acceptedId(uuid, q.period()))
                || !pool(QuestScope.SOLO, q.period()).contains(q) || isCompleted(uuid.toString(), id)) return false;
        if (!dao.finishSolo(uuid.toString(), q, progress(uuid.toString(), id), true)) return false;
        abandoned.add(ownerKey(uuid.toString(), id));
        accepted.get(uuid).remove(q.period(), id);
        return true;
    }

    public enum Acceptance {
        ACCEPTED("§aQuête acceptée"), BUSY("§cUne quête de cette période est active"),
        LOADING("§eChargement en cours, réessaie"), EXPIRED("§eQuête indisponible ou renouvelée"),
        FAILED("§cEnregistrement impossible, réessaie");

        public final String message;
        Acceptance(String message) { this.message = message; }
    }

    /** Conserve le point d’entrée pour les intégrations qui attendent un booléen. */
    public boolean acceptSolo(Player player, String instanceId) {
        var result = tryAcceptSolo(player, instanceId);
        player.sendMessage(result.message);
        return result == Acceptance.ACCEPTED;
    }

    public Acceptance tryAcceptSolo(Player player, String instanceId) {
        GeneratedQuest quest = byId(instanceId);
        if (quest == null || quest.scope() != QuestScope.SOLO) return Acceptance.EXPIRED;
        UUID uuid = player.getUniqueId();
        if (!loadedPlayers.contains(uuid)) {
            loadPlayer(uuid);
            return Acceptance.LOADING;
        }
        if (!pool(QuestScope.SOLO, quest.period()).contains(quest)
                || abandoned.contains(ownerKey(uuid.toString(), instanceId)) || isCompleted(uuid.toString(), instanceId))
            return Acceptance.EXPIRED;
        String current = acceptedId(uuid, quest.period());
        if (current != null && !current.equals(instanceId) && byId(current) != null && !isCompleted(uuid.toString(), current))
            return Acceptance.BUSY;
        if (!dao.saveProgress(uuid.toString(), instanceId, progress(uuid.toString(), instanceId), true, false))
            return Acceptance.FAILED;
        accepted.computeIfAbsent(uuid, id -> new EnumMap<>(QuestPeriod.class)).put(quest.period(), instanceId);
        return Acceptance.ACCEPTED;
    }

    public void addProgress(Player player, QuestObjectiveType type, String targetKey, int amount) {
        if (player == null || amount <= 0) return;
        UUID uuid = player.getUniqueId();
        for (QuestPeriod period : QuestPeriod.values()) {
            String acceptedId = acceptedId(uuid, period);
            if (acceptedId != null) {
                GeneratedQuest q = byId(acceptedId);
                if (q != null && pool(QuestScope.SOLO, period).contains(q) && matches(q, type, targetKey) && !isCompleted(uuid.toString(), q.id())) {
                    bump(uuid.toString(), q, amount, player);
                }
            }
        }
        Faction fac = plugin.getFactionManager().getPlayerFaction(uuid);
        if (fac == null) return;
        String facOwner = "f:" + fac.getId();
        for (QuestPeriod period : QuestPeriod.values()) {
            for (GeneratedQuest q : pool(QuestScope.FACTION, period)) {
                if (winners.containsKey(q.id())) continue;
                if (!matches(q, type, targetKey)) continue;
                // La dernière action doit figurer dans le classement avant le versement synchrone.
                int credited = creditContribution(contributions.computeIfAbsent(q.id(), id -> new ConcurrentHashMap<>()),
                        uuid, q.amount() - progress(facOwner, q.id()), amount);
                if (credited == 0) continue;
                dirty.add("c:" + q.id() + ":" + uuid);
                bump(facOwner, q, credited, player);
            }
        }
    }

    static int creditContribution(Map<UUID, Integer> scores, UUID member, int remaining, int amount) {
        int credited = Math.min(remaining, amount);
        if (credited <= 0) return 0;
        scores.merge(member, credited, Integer::sum);
        return credited;
    }

    private boolean matches(GeneratedQuest q, QuestObjectiveType type, String targetKey) {
        return q.objective() == type && q.targetKey().equalsIgnoreCase(targetKey);
    }

    private void bump(String ownerId, GeneratedQuest quest, int amount, Player actor) {
        String key = ownerKey(ownerId, quest.id());
        int next = Math.min(quest.amount(), amounts.merge(key, amount, Integer::sum));
        amounts.put(key, next);
        boolean solo = quest.scope() == QuestScope.SOLO;
        if (solo && next >= quest.amount() && !dao.finishSolo(ownerId, quest, next, false)) {
            if (actor != null) actor.sendMessage("§cValidation impossible. Réessaie ou reconnecte-toi.");
            return;
        }
        boolean justDone = next >= quest.amount() && completed.add(key);
        if (!solo || !justDone) markDirty(ownerId, quest.id(), solo, justDone);
        if (actor != null && justDone && quest.scope() == QuestScope.SOLO) {
            accepted.get(actor.getUniqueId()).remove(quest.period(), quest.id());
            completeSolo(actor, quest);
        }
        if (justDone && quest.scope() == QuestScope.FACTION && ownerId.startsWith("f:")) {
            int facId = Integer.parseInt(ownerId.substring(2));
            completeFaction(quest, facId);
        }
    }

    private void completeSolo(Player player, GeneratedQuest quest) {
        QuestRewards.givePeriodKey(plugin, player, quest.period());
        if (quest.rare()) QuestRewards.notify(plugin,player,"§bQuête rare validée pour le prestige.");
        if (quest.bonusCantox() > 0) {
            plugin.getEconomyManager().deposit(player, quest.bonusCantox());
            QuestRewards.notify(plugin,player,"§8[§6Quêtes§8] §aBonus : §e" + quest.bonusCantox() + " Cantox");
        }
        if (quest.bonusLives() > 0 && plugin.getConfigManager().isLivesGameplayEnabled()) {
            plugin.getLifeManager().addLife(player.getUniqueId(), quest.bonusLives());
            QuestRewards.notify(plugin,player,"§8[§6Quêtes§8] §aBonus : §e+" + quest.bonusLives() + " vie");
        }
        QuestRewards.notify(plugin,player,"§8[§6Quêtes§8] §aQuête terminée : §e" + quest.title());
        if (plugin.getSeasonPass() != null) {
            plugin.getSeasonPass().grantPlayXp(player.getUniqueId(),
                    fr.cantale.plugin.cosmetics.SeasonPassRules.XP_QUEST);
        }
        if (plugin.getCollectionManager() != null) {
            plugin.getCollectionManager().add(player.getUniqueId(), "quests", "TOTAL", 1);
        }
        if (plugin.getPrestigeManager() != null) {
            plugin.getPrestigeManager().addPlayerPoints(player.getUniqueId(),
                    fr.cantale.plugin.prestige.PrestigeRules.QUEST_PLAYER_POINTS);
        }
        maybeClaimSetBonus(player, quest.period());
    }

    private void maybeClaimSetBonus(Player player, QuestPeriod period) {
        String poolKey = poolId(QuestScope.SOLO, period);
        List<GeneratedQuest> list = pool(QuestScope.SOLO, period);
        if (list.isEmpty()) return;
        for (GeneratedQuest q : list) {
            if (!isCompleted(player.getUniqueId().toString(), q.id())) return;
        }
        String claimKey = player.getUniqueId() + ":SET:" + poolKey;
        if (!setClaimed.add(claimKey)) return;
        dirty.add("s:" + claimKey);
        CrateType extra = switch (period) {
            case DAILY -> CrateType.EPIC;
            case WEEKLY -> CrateType.MYTHIC;
            case MONTHLY -> CrateType.MYTHIC;
            case SEASONAL -> CrateType.LEGENDARY;
        };
        QuestRewards.giveCrate(plugin, player, extra);
        QuestRewards.notify(plugin,player,"§8[§6Quêtes§8] §6Toutes les quêtes " + period.french().toLowerCase()
                + "s sont finies — tu reçois une clé bonus !");
    }

    private void completeFaction(GeneratedQuest quest, int factionId) {
        if (winners.putIfAbsent(quest.id(), factionId) != null) return;
        dirty.add("w:" + quest.id());
        Faction faction = plugin.getFactionManager().getFaction(factionId);
        if (faction == null) return;
        if (plugin.getPrestigeManager() != null) {
            plugin.getPrestigeManager().addKingdomPoints(faction,
                    fr.cantale.plugin.prestige.PrestigeRules.FACTION_QUEST_KINGDOM_POINTS);
        }
        plugin.getFactionManager().saveFaction(faction);
        Bukkit.broadcastMessage("§8[§6Quêtes Royaume§8] §e" + faction.getName()
                + " §agagne §f" + quest.title() + " §7(+"
                + fr.cantale.plugin.prestige.PrestigeRules.FACTION_QUEST_KINGDOM_POINTS + " prestige).");

        Map<UUID, Integer> contrib = new HashMap<>();
        for (Map.Entry<UUID, Integer> e : contributions.getOrDefault(quest.id(), Map.of()).entrySet()) {
            Faction memberFac = plugin.getFactionManager().getPlayerFaction(e.getKey());
            if (memberFac != null && memberFac.getId() == factionId) {
                contrib.put(e.getKey(), e.getValue());
            }
        }
        List<Map.Entry<UUID, Integer>> ranked = new ArrayList<>(contrib.entrySet());
        ranked.sort(Map.Entry.<UUID, Integer>comparingByValue().reversed());

        for (UUID uuid : contrib.keySet()) {
            plugin.getEconomyManager().addBalance(uuid, config.participantCantox());
            if (plugin.getCollectionManager() != null) {
                plugin.getCollectionManager().add(uuid, "quests", "TOTAL", 1);
            }
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                QuestRewards.notify(plugin,p,"§8[§6Quêtes Royaume§8] §a+" + config.participantCantox()
                        + " Cantox pour ta participation.");
            }
        }
        List<Integer> topC = config.topCantox();
        List<CrateType> topK = config.topKeys();
        for (int i = 0; i < ranked.size() && i < topC.size(); i++) {
            UUID uuid = ranked.get(i).getKey();
            plugin.getEconomyManager().addBalance(uuid, topC.get(i));
            Player p = Bukkit.getPlayer(uuid);
            if (i < topK.size() && p != null) {
                QuestRewards.giveCrate(plugin, p, topK.get(i));
            } else if (i < topK.size()) {
                fr.cantale.plugin.crate.RewardReserve.queue(plugin,uuid,"Quête du royaume",
                        plugin.getCrateManager().createCrateItem(topK.get(i)));
            }
            if (p != null) {
                QuestRewards.notify(plugin,p,"§8[§6Quêtes Royaume§8] §6Top " + (i + 1) + " contributeur : §e+"
                        + topC.get(i) + " Cantox");
            }
        }
        if (quest.period() == QuestPeriod.WEEKLY
                && ThreadLocalRandom.current().nextDouble() * 100 < config.weeklySpawnerChance()) {
            Player best = ranked.isEmpty() ? null : Bukkit.getPlayer(ranked.get(0).getKey());
            if (!ranked.isEmpty()) {
                SpawnerManager sm = plugin.getSpawnerManager();
                ItemStack spawner = sm.rollCrateSpawner(CrateType.RARE);
                if (spawner != null) {
                    if(best==null) fr.cantale.plugin.crate.RewardReserve.queue(plugin,ranked.get(0).getKey(),"Quête hebdomadaire",spawner);
                    else fr.cantale.plugin.crate.RewardReserve.give(plugin,best,"Quête hebdomadaire",List.of(spawner));
                    if(best!=null) QuestRewards.notify(plugin,best,"§8[§6Quêtes Royaume§8] §dTu reçois un spawner (bonus hebdo) !");
                }
            }
        }
    }

    public void addDistance(Player player, int blocks) {
        addProgress(player, QuestObjectiveType.DISTANCE, "WALK", blocks);
    }

    private void ensurePool(QuestScope scope, QuestPeriod period) {
        String id = poolId(scope, period);
        if (pools.containsKey(id)) return;
        String stored = dao.loadPool(id);
        if (stored != null && !stored.isBlank()) {
            List<GeneratedQuest> loaded = new ArrayList<>();
            for (String line : stored.split("\n")) {
                GeneratedQuest q = GeneratedQuest.deserialize(line);
                if (q != null) loaded.add(q);
            }
            if (!loaded.isEmpty()) {
                int target = Math.min(config.poolSize(scope, period), config.templates().size());
                if (loaded.size() < target) {
                    // Conserver les objectifs déjà acceptés et les gagnants, compléter le tirage en cours.
                    QuestRotation.expand(loaded, generate(scope, period, id, id.hashCode(), false), target);
                    dao.savePool(id, loaded.stream().map(GeneratedQuest::serialize)
                            .collect(java.util.stream.Collectors.joining("\n")));
                }
                pools.put(id, loaded);
                return;
            }
        }
        List<GeneratedQuest> generated = generate(scope, period, id);
        pools.put(id, generated);
        StringBuilder sb = new StringBuilder();
        for (GeneratedQuest q : generated) {
            if (!sb.isEmpty()) sb.append('\n');
            sb.append(q.serialize());
        }
        dao.savePool(id, sb.toString());
    }

    public void refreshPools() {
        seasons.tickAuto();
        pruneStalePools();
        for (QuestScope scope : QuestScope.values()) {
            for (QuestPeriod period : QuestPeriod.values()) {
                ensurePool(scope, period);
            }
        }
    }

    private void pruneStalePools() {
        Set<String> current = new HashSet<>();
        for (QuestScope scope : QuestScope.values()) {
            for (QuestPeriod period : QuestPeriod.values()) {
                current.add(poolId(scope, period));
            }
        }
        pools.keySet().removeIf(k -> !current.contains(k));
        for (Map<QuestPeriod, String> map : accepted.values()) {
            map.entrySet().removeIf(e -> byId(e.getValue()) == null);
        }
    }

    private List<GeneratedQuest> generate(QuestScope scope, QuestPeriod period, String poolId) {
        return generate(scope, period, poolId, poolId.hashCode(), true);
    }

    private List<GeneratedQuest> generate(QuestScope scope, QuestPeriod period, String poolId, long seed, boolean rarities) {
        java.util.Random rng = new java.util.Random(seed);
        List<QuestTemplate> source = QuestRotation.shuffle(config.templates(), rng);
        int n = Math.min(config.poolSize(scope, period), source.size());
        List<GeneratedQuest> out = new ArrayList<>();
        double mult = config.amountMultiplier(period, scope);
        for (int i = 0; i < n; i++) {
            QuestTemplate t = source.get(i);
            int base = Math.max(1, (int) Math.round(t.dailyAmount() * mult));
            int var = config.variancePercent();
            if (var > 0) {
                int delta = Math.max(1, base * var / 100);
                base = Math.max(1, base + rng.nextInt(delta * 2 + 1) - delta);
            }
            int bonusC = 0;
            if (scope == QuestScope.SOLO && rng.nextDouble() * 100 < config.bonusChance()) {
                bonusC = rng.nextInt(config.bonusCantoxMin(), config.bonusCantoxMax() + 1);
            }
            String instId = poolId + ":" + t.id();
            var quest = new GeneratedQuest(instId, t.id(), t.title(), t.objective(), t.targetKey(),
                    base, period, scope, bonusC, 0, false);
            out.add(rarities && i % 4 == 0 ? QuestRotation.asRare(quest) : quest);
        }
        return out;
    }

    private String poolId(QuestScope scope, QuestPeriod period) {
        return scope.name() + ":" + period.name() + ":" + seasons.poolKey(period);
    }

    private static String ownerKey(String ownerId, String instanceId) {
        return ownerId + "|" + instanceId;
    }

    private void markDirty(String ownerId, String instanceId, boolean acceptedFlag, boolean completedFlag) {
        dirty.add("p:" + ownerId + "|" + instanceId + "|" + (acceptedFlag ? 1 : 0) + "|" + (completedFlag ? 1 : 0));
    }

    public void loadPlayer(UUID uuid) {
        if (loadedPlayers.contains(uuid)) return;
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            var rows = dao.loadProgress(uuid.toString());
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (rows.isEmpty() || !loadedPlayers.add(uuid)) return;
                for (QuestDAO.ProgressRow row : rows.get()) {
                    if (!row.instanceId().startsWith("SET:") && byId(row.instanceId()) == null) continue;
                    String key = ownerKey(row.ownerId(), row.instanceId());
                    amounts.put(key, row.amount());
                    if (row.abandoned()) abandoned.add(key);
                    if (row.completed()) completed.add(key);
                    if (row.accepted() && !row.completed() && !row.abandoned()) {
                        GeneratedQuest q = byId(row.instanceId());
                        if (q != null && q.scope() == QuestScope.SOLO)
                            accepted.computeIfAbsent(uuid, id -> new EnumMap<>(QuestPeriod.class)).put(q.period(), q.id());
                    }
                    if (row.instanceId().startsWith("SET:")) setClaimed.add(uuid + ":" + row.instanceId());
                }
            });
        });
    }

    public void adminReroll(QuestScope scope, QuestPeriod period) {
        String id = poolId(scope, period);
        pools.remove(id);
        List<GeneratedQuest> generated = generate(scope, period, id, System.nanoTime(), true);
        pools.put(id, generated);
        pruneStalePools();
        StringBuilder sb = new StringBuilder();
        for (GeneratedQuest q : generated) {
            if (!sb.isEmpty()) sb.append('\n');
            sb.append(q.serialize());
        }
        dao.savePool(id, sb.toString());
    }

    private void flush() {
        Set<String> snapshot = new HashSet<>(dirty);
        dirty.removeAll(snapshot);
        for (String token : snapshot) {
            try {
                if (token.startsWith("p:")) {
                    String[] p = token.substring(2).split("\\|", -1);
                    if (p.length < 4) continue;
                    String owner = p[0];
                    String inst = p[1];
                    boolean acc = "1".equals(p[2]);
                    boolean done = "1".equals(p[3]);
                    int amt = amounts.getOrDefault(ownerKey(owner, inst), 0);
                    if (!dao.saveProgress(owner, inst, amt, acc, done)) dirty.add(token);
                } else if (token.startsWith("c:")) {
                    int last = token.lastIndexOf(':');
                    String uuidPart = token.substring(last + 1);
                    String instId = token.substring(2, last);
                    UUID uuid = UUID.fromString(uuidPart);
                    int amt = contributions.getOrDefault(instId, Map.of()).getOrDefault(uuid, 0);
                    dao.saveContribution(instId, uuid, amt);
                } else if (token.startsWith("w:")) {
                    String inst = token.substring(2);
                    Integer fac = winners.get(inst);
                    if (fac != null) dao.saveWinner(inst, fac);
                } else if (token.startsWith("s:")) {
                    String rest = token.substring(2);
                    int idx = rest.indexOf(":SET:");
                    if (idx > 0) {
                        String uuid = rest.substring(0, idx);
                        String pool = rest.substring(idx + 5);
                        dao.saveProgress(uuid, "SET:" + pool, 1, false, true);
                    }
                }
            } catch (Exception e) {
                plugin.getLogger().warning("[Quêtes] flush " + token + " : " + e.getMessage());
            }
        }
    }

    public List<Map.Entry<Integer, Integer>> factionRanking(String instanceId) {
        List<Map.Entry<Integer, Integer>> ranks = new ArrayList<>();
        String suffix = "|" + instanceId;
        for (Map.Entry<String, Integer> e : amounts.entrySet()) {
            if (!e.getKey().endsWith(suffix) || !e.getKey().startsWith("f:")) continue;
            String owner = e.getKey().substring(0, e.getKey().length() - suffix.length());
            try {
                int facId = Integer.parseInt(owner.substring(2));
                ranks.add(Map.entry(facId, e.getValue()));
            } catch (NumberFormatException ignored) {
            }
        }
        ranks.sort(Comparator.comparingInt((Map.Entry<Integer, Integer> e) -> e.getValue()).reversed());
        return ranks;
    }
}
