package fr.cantale.plugin;

import org.bukkit.Bukkit;
import fr.cantale.plugin.config.ConfigManager;
import fr.cantale.plugin.database.DatabaseManager;
import fr.cantale.plugin.lives.LifeManager;
import fr.cantale.plugin.factions.FactionManager;
import fr.cantale.plugin.economy.EconomyManager;
import fr.cantale.plugin.economy.BankManager;
import fr.cantale.plugin.auction.AuctionManager;
import fr.cantale.plugin.trade.TradeManager;
import fr.cantale.plugin.custom.CustomItemManager;
import fr.cantale.plugin.custom.CustomItemListener;
import fr.cantale.plugin.ui.UIManager;
import fr.cantale.plugin.ui.map.MapUI;
import fr.cantale.plugin.teleport.HomeManager;
import fr.cantale.plugin.teleport.WarpManager;
import fr.cantale.plugin.teleport.FWarpManager;
import fr.cantale.plugin.listeners.ClaimListener;
import fr.cantale.plugin.listeners.PlayerListener;
import fr.cantale.plugin.listeners.ResourcePackStatusListener;
import fr.cantale.plugin.listeners.ChatListener;
import fr.cantale.plugin.listeners.AfkListener;
import fr.cantale.plugin.discord.DiscordBot;
import fr.cantale.plugin.discord.DiscordConfig;
import fr.cantale.plugin.tasks.AfkCheckTask;
import fr.cantale.plugin.commands.CantaleCommand;
import fr.cantale.plugin.commands.LifeCommand;
import fr.cantale.plugin.commands.ListCommand;
import fr.cantale.plugin.commands.AuctionCommand;
import fr.cantale.plugin.commands.TradeCommand;
import fr.cantale.plugin.commands.PayCommand;
import fr.cantale.plugin.commands.BalanceCommand;
import fr.cantale.plugin.commands.FactionCommand;
import fr.cantale.plugin.commands.ProfileCommand;
import fr.cantale.plugin.commands.CustomItemCommand;
import fr.cantale.plugin.commands.HomeCommand;
import fr.cantale.plugin.commands.WarpCommand;
import fr.cantale.plugin.commands.FwCommand;
import fr.cantale.plugin.commands.EventsCommand;
import fr.cantale.plugin.commands.SpawnCommand;
import fr.cantale.plugin.commands.RtpCommand;
import fr.cantale.plugin.commands.ModerationCommand;
import fr.cantale.plugin.commands.WantedCommand;
import fr.cantale.plugin.commands.PrivateChestCommand;
import fr.cantale.plugin.commands.AdminCommand;
import fr.cantale.plugin.commands.PasdicCommand;
import fr.cantale.plugin.commands.ModHelpCommand;
import fr.cantale.plugin.commands.VanishCommand;
import fr.cantale.plugin.commands.PermissionCommand;
import fr.cantale.plugin.commands.UnbanIpCommand;
import fr.cantale.plugin.commands.LeaderboardCommand;
import fr.cantale.plugin.commands.LastDeathCommand;
import fr.cantale.plugin.commands.OptimizeCommand;
import fr.cantale.plugin.rank.RankManager;
import fr.cantale.plugin.rank.PlayerRank;
import fr.cantale.plugin.commands.RankCommand;
import fr.cantale.plugin.commands.EnderChestCommand;
import fr.cantale.plugin.commands.Pc2Command;
import fr.cantale.plugin.commands.DayCommand;
import fr.cantale.plugin.serialkiller.SerialKillerManager;
import fr.cantale.plugin.map.MapIntegrationListener;
import fr.cantale.plugin.cooldown.CooldownManager;
import fr.cantale.plugin.tasks.ClearLagTask;
import fr.cantale.plugin.tasks.TerritoryTaxTask;
import fr.cantale.plugin.tasks.SecretTaxTask;
import fr.cantale.plugin.protection.SpawnProtection;
import fr.cantale.plugin.moderation.ActionLogger;
import fr.cantale.plugin.performance.ChunkLoader;
import fr.cantale.plugin.performance.AsyncTaskManager;
import fr.cantale.plugin.tutorial.TutorialManager;
import fr.cantale.plugin.npc.NPCManager;
import fr.cantale.plugin.diplomacy.DiplomacyManager;
import fr.cantale.plugin.cache.RedisCache;
import fr.cantale.plugin.permissions.PermissionManager;
import fr.cantale.plugin.optimization.ServerOptimizer;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.plugin.java.JavaPlugin;

public class CantalePlugin extends JavaPlugin {

    private static CantalePlugin instance;
    private ConfigManager configManager;
    private DatabaseManager databaseManager;
    private LifeManager lifeManager;
    private FactionManager factionManager;
    private fr.cantale.plugin.factions.AdminBypassManager adminBypassManager;
    private fr.cantale.plugin.rank.RankPermissionBridge rankPermissionBridge;
    private EconomyManager economyManager;
    private AuctionManager auctionManager;
    private BankManager bankManager;
    private TradeManager tradeManager;
    private HomeManager homeManager;
    private WarpManager warpManager;
    private FWarpManager fWarpManager;
    private fr.cantale.plugin.factions.FactionWarpManager factionWarpManager;
    private MapUI mapUI;
    private fr.cantale.plugin.map.ClientMapBridge clientMapBridge;
    private SpawnCommand spawnCommand;
    private RtpCommand rtpCommand;
    private SpawnProtection spawnProtection;
    private AfkListener afkListener;
    private ActionLogger actionLogger;
    private ChunkLoader chunkLoader;
    private AsyncTaskManager asyncTaskManager;
    private TutorialManager tutorialManager;
    private fr.cantale.plugin.prestige.PrestigeManager prestigeManager;
    private fr.cantale.plugin.economy.CouronnesManager couronnesManager;
    private fr.cantale.plugin.rank.SubscriptionManager subscriptionManager;
    private fr.cantale.plugin.rshop.KingdomShopManager kingdomShopManager;
    private fr.cantale.plugin.rshop.KingdomShopChat kingdomShopChat;
    private fr.cantale.plugin.listeners.DeathLootListener deathLootListener;
    private fr.cantale.plugin.diplomacy.CasusBelliManager casusBelliManager;
    private fr.cantale.plugin.siege.KingdomHeartManager kingdomHeartManager;
    private fr.cantale.plugin.siege.SiegeKitListener siegeKitListener;
    private fr.cantale.plugin.leaderboard.KingdomRankingManager kingdomRankingManager;
    private fr.cantale.plugin.season.SeasonSoftResetService seasonSoftResetService;
    private fr.cantale.plugin.factions.permissions.FactionPermissionManager factionPermissionManager;
    private fr.cantale.plugin.factions.HeritageChunkDAO heritageChunkDAO;
    private NPCManager npcManager;
    private DiplomacyManager diplomacyManager;
    private RedisCache redisCache;
    private CooldownManager cooldownManager;
    private AdminCommand adminCommand;
    private ModerationCommand moderationCommand;
    private WantedCommand wantedCommand;
    private PrivateChestCommand privateChestCommand;
    private PasdicCommand pasdicCommand;
    private fr.cantale.plugin.factions.pasdic.PasdicService pasdicService;
    private fr.cantale.plugin.factions.secret.SecretTaxManager secretTaxManager;
    private fr.cantale.plugin.factions.raid.RaidManager raidManager;
    private fr.cantale.plugin.siege.SiegeManager siegeManager;
    private fr.cantale.plugin.skills.SkillService skillService;
    private fr.cantale.plugin.world.ResourceWorldMaintainer resourceMaintainer;
    private fr.cantale.plugin.world.KothController kothController;
    private fr.cantale.plugin.events.MinigameManager minigameManager;
    private fr.cantale.plugin.wanted.WantedPingTask wantedPingTask;
    private fr.cantale.plugin.discord.DiscordRelay discordRelay;
    private fr.cantale.plugin.moderation.SanctionRelay sanctionRelay;
    private fr.cantale.plugin.discord.DiscordLinkService discordLinkService;
    private VanishCommand vanishCommand;
    private PermissionManager permissionManager;
    private RankManager rankManager;
    private UIManager uiManager;
    private fr.cantale.plugin.commands.WelcomeCommand welcomeCommand;
    private fr.cantale.plugin.crate.CrateManager crateManager;
    private fr.cantale.plugin.crate.LegendaryTicketManager legendaryTicketManager;
    private CustomItemManager customItemManager;
    private ServerOptimizer serverOptimizer;
    private fr.cantale.plugin.optimization.PerformanceGovernor performanceGovernor;
    private fr.cantale.plugin.optimization.MobStackManager mobStackManager;
    private fr.cantale.plugin.optimization.ItemMergeManager itemMergeManager;
    private fr.cantale.plugin.database.FortifiedChunkDAO fortifiedChunkDAO;
    private fr.cantale.plugin.vote.VoteDAO voteDAO;
    private fr.cantale.plugin.vote.VoteRewardManager voteRewardManager;
    private fr.cantale.plugin.vote.VoteListener voteListener;
    private DiscordBot discordBot;
    private fr.cantale.plugin.chatbot.faq.FaqCore faqCore;
    private fr.cantale.plugin.tag.TagManager tagManager;
    private fr.cantale.plugin.tasks.ClearLagTask clearLagTask;
    private fr.cantale.plugin.teleport.TeleportDelayManager teleportDelayManager;
    private fr.cantale.plugin.teleport.TpaManager tpaManager;
    private fr.cantale.plugin.anticheat.AntiCheatManager antiCheatManager;
    private fr.cantale.plugin.combat.CombatTagManager combatTagManager;
    private fr.cantale.plugin.shop.ShopManager shopManager;
    private fr.cantale.plugin.shop.CustomShopService customShopService;
    private fr.cantale.plugin.custom.StatioLytrasService statioLytrasService;
    private fr.cantale.plugin.commands.FlyCommand flyCommand;
    private fr.cantale.plugin.events.EventSystemsManager eventSystemsManager;
    private fr.cantale.plugin.ui.bossbar.RotatingBossBarManager rotatingBossBarManager;
    private fr.cantale.plugin.web.ServerStatusTask serverStatusTask;
    private fr.cantale.plugin.web.WebFactionBridge webFactionBridge;
    private fr.cantale.plugin.web.WebChatBridge webChatBridge;
    private fr.cantale.plugin.web.WebAdminBridge webAdminBridge;
    private fr.cantale.plugin.spawners.SpawnerManager spawnerManager;
    private fr.cantale.plugin.quests.QuestEngine questEngine;
    private fr.cantale.plugin.collections.CollectionManager collectionManager;
    private fr.cantale.plugin.combattant.CombattantManager combattantManager;
    private fr.cantale.plugin.moderation.PlayerLockManager playerLockManager;
    private fr.cantale.plugin.lang.MessageService messages;
    private fr.cantale.plugin.network.VelocityGuardListener velocityGuard;
    private fr.cantale.plugin.cosmetics.SeasonPassService seasonPass;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        this.configManager = new ConfigManager(this);
        try {
            this.messages = fr.cantale.plugin.lang.MessageService.load(this);
        } catch (java.io.IOException e) {
            getLogger().severe("Bundles de langue illisibles : " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this.messages, this);
        this.velocityGuard = new fr.cantale.plugin.network.VelocityGuardListener(this);
        getServer().getPluginManager().registerEvents(this.velocityGuard, this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.network.ProtocolGuardListener(this), this);
        this.velocityGuard.logStartup();
        fr.cantale.plugin.world.WorldBootstrap.ensure(this);
        this.databaseManager = new DatabaseManager(this);
        this.factionManager = new FactionManager(this);
        this.databaseManager.init();
        this.seasonPass = new fr.cantale.plugin.cosmetics.SeasonPassService(this);
        this.seasonPass.start();
        getServer().getPluginManager().registerEvents(this.seasonPass, this);
        this.skillService = new fr.cantale.plugin.skills.SkillService(this);
        this.skillService.load();
        // Si la DB n'est pas disponible au démarrage, planifier des reconnexions asynchrones
        if (!this.databaseManager.isConnected()) {
            getLogger().warning("DB indisponible — planification des tentatives de reconnexion automatiques.");
            this.databaseManager.scheduleReconnect(12, 20L * 5, 20L * 10);
        }

        this.lifeManager = new LifeManager(this);
        this.prestigeManager = new fr.cantale.plugin.prestige.PrestigeManager(this);
        this.factionPermissionManager = new fr.cantale.plugin.factions.permissions.FactionPermissionManager(this);
        this.heritageChunkDAO = new fr.cantale.plugin.factions.HeritageChunkDAO(this);
        this.heritageChunkDAO.load();
        this.kingdomShopManager = new fr.cantale.plugin.rshop.KingdomShopManager(this);
        this.kingdomShopChat = new fr.cantale.plugin.rshop.KingdomShopChat(this);
        this.economyManager = new EconomyManager(this);
        this.couronnesManager = new fr.cantale.plugin.economy.CouronnesManager(this);
        this.subscriptionManager = new fr.cantale.plugin.rank.SubscriptionManager(this);
        this.customShopService = new fr.cantale.plugin.shop.CustomShopService(this);
        this.statioLytrasService = new fr.cantale.plugin.custom.StatioLytrasService(this);
        this.bankManager = new BankManager(this);
        this.auctionManager = new AuctionManager(this);
        // Charger les listings d'enchères uniquement si la BDD est disponible.
        if (this.databaseManager.isConnected()) {
            this.auctionManager.loadListings();
        } else {
            getLogger().warning("Base de données non disponible — chargement des listings d'enchères différé.");
            // Réessayer périodiquement (toutes les 10s) jusqu'à succès (max 12 tentatives = 2 minutes)
            new BukkitRunnable() {
                private int attempts = 0;

                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            auctionManager.loadListings();
                            getLogger().info("Listings d'enchères chargés après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement des listings après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger les listings d'enchères : la BDD reste inaccessible après plusieurs tentatives.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        this.tradeManager = new TradeManager(this);
        this.homeManager = new HomeManager(this);
        this.warpManager = new WarpManager(this);
        this.fWarpManager = new FWarpManager(this);
        this.factionWarpManager = new fr.cantale.plugin.factions.FactionWarpManager(this);
        if (this.databaseManager.isConnected()) {
            this.warpManager.loadWarps();
            this.fWarpManager.loadFWarps();
        } else {
            getLogger().warning("DB inaccessible — chargement des warps différé.");
            new BukkitRunnable() {
                private int attempts = 0;
                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            warpManager.loadWarps();
                            fWarpManager.loadFWarps();
                            getLogger().info("Warps chargés après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement des warps après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger les warps : la BDD reste inaccessible.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        // Carte in-game (tuiles FILLED_MAP) : module conservé mais dormant par défaut.
        // La visualisation carte est assurée par le mod client Cantale (bridge cantale:map,
        // toujours actif) — l'ancienne map d'items n'est plus utile en jeu.
        if (getConfig().getBoolean("map.enabled", false)) {
            this.mapUI = new MapUI(this);
        } else {
            getLogger().info("[Map] Module in-game désactivé (carte fournie par le mod client).");
        }
        this.cooldownManager = new CooldownManager();
        this.adminBypassManager = new fr.cantale.plugin.factions.AdminBypassManager(this);
        this.spawnCommand = new SpawnCommand(this);
        this.rtpCommand = new RtpCommand(this);
        this.spawnProtection = new SpawnProtection(this);
        this.spawnProtection.loadProtectedZones();
        this.afkListener = new AfkListener(this);
        this.actionLogger = new ActionLogger(this);
        this.chunkLoader = new ChunkLoader(this);
        this.asyncTaskManager = new AsyncTaskManager(this);
        // Préchauffage async des chunks du spawn, décalé pour laisser le boot finir
        Bukkit.getScheduler().runTaskLater(this, () -> this.chunkLoader.prewarmSpawn(), 40L);
        this.tutorialManager = new TutorialManager(this);
        this.npcManager = new NPCManager(this);
        if (this.databaseManager.isConnected()) {
            this.npcManager.loadNPCs();
            Bukkit.getScheduler().runTaskLater(this, () -> this.npcManager.ensureHubNpcs(), 60L);
        } else {
            getLogger().warning("DB inaccessible — chargement des NPC différé.");
            new BukkitRunnable() {
                private int attempts = 0;
                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            npcManager.loadNPCs();
                            getLogger().info("NPC chargés après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement des NPC après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger les NPC : la BDD reste inaccessible.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        this.diplomacyManager = new DiplomacyManager(this);
        if (this.databaseManager.isConnected()) {
            this.diplomacyManager.loadDiplomacy();
        } else {
            getLogger().warning("DB inaccessible — chargement de la diplomatie différé.");
            new BukkitRunnable() {
                private int attempts = 0;
                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            diplomacyManager.loadDiplomacy();
                            getLogger().info("Diplomatie chargée après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement de la diplomatie après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger la diplomatie : la BDD reste inaccessible.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        // Bridge vers le mod client Cantale (canal cantale:map) — nécessite FactionManager,
        // DiplomacyManager, WarpManager et HomeManager déjà initialisés (utilisés à l'envoi)
        this.clientMapBridge = new fr.cantale.plugin.map.ClientMapBridge(this);
        this.clientMapBridge.register();
        this.discordLinkService = new fr.cantale.plugin.discord.DiscordLinkService(this);
        this.secretTaxManager = new fr.cantale.plugin.factions.secret.SecretTaxManager(this);
        this.raidManager = new fr.cantale.plugin.factions.raid.RaidManager(this);
        this.raidManager.startTracking();
        this.siegeManager = new fr.cantale.plugin.siege.SiegeManager(this);
        this.siegeManager.start();
        this.kingdomHeartManager = new fr.cantale.plugin.siege.KingdomHeartManager(this);
        this.kingdomHeartManager.load();
        this.casusBelliManager = new fr.cantale.plugin.diplomacy.CasusBelliManager(this);
        this.kingdomRankingManager = new fr.cantale.plugin.leaderboard.KingdomRankingManager(this);
        this.seasonSoftResetService = new fr.cantale.plugin.season.SeasonSoftResetService(this);
        this.deathLootListener = new fr.cantale.plugin.listeners.DeathLootListener(this);
        this.siegeKitListener = new fr.cantale.plugin.siege.SiegeKitListener(this);
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (casusBelliManager != null) {
                casusBelliManager.tickExpire();
            }
        }, 20L * 60, 20L * 60);
        this.resourceMaintainer = new fr.cantale.plugin.world.ResourceWorldMaintainer(this);
        this.resourceMaintainer.start();
        this.discordRelay = new fr.cantale.plugin.discord.DiscordRelay(this);
        this.sanctionRelay = new fr.cantale.plugin.moderation.SanctionRelay(this);
        this.kothController = new fr.cantale.plugin.world.KothController(this);
        this.kothController.start();
        this.minigameManager = new fr.cantale.plugin.events.MinigameManager(this);
        this.minigameManager.start();
        this.redisCache = new RedisCache(this);
        this.redisCache.init();
        this.adminCommand = new AdminCommand(this);
        this.moderationCommand = new ModerationCommand(this);
        if (this.databaseManager.isConnected()) {
            this.moderationCommand.getMuteManager().loadMutes();
        } else {
            getLogger().warning("DB inaccessible — chargement des mutes différé.");
            new BukkitRunnable() {
                private int attempts = 0;
                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            moderationCommand.getMuteManager().loadMutes();
                            getLogger().info("Mutes chargés après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement des mutes après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger les mutes : la BDD reste inaccessible.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        this.wantedCommand = new WantedCommand(this);
        this.wantedPingTask = new fr.cantale.plugin.wanted.WantedPingTask(this);
        this.wantedPingTask.start();
        if (this.databaseManager.isConnected()) {
            this.wantedCommand.getWantedManager().loadWanted();
        } else {
            getLogger().warning("DB inaccessible — chargement des primes (wanted) différé.");
            new BukkitRunnable() {
                private int attempts = 0;
                @Override
                public void run() {
                    attempts++;
                    if (databaseManager.isConnected()) {
                        try {
                            wantedCommand.getWantedManager().loadWanted();
                            getLogger().info("Primes chargées après reconnexion DB.");
                        } catch (Exception e) {
                            getLogger().warning("Erreur lors du chargement des primes après reconnexion : " + e.getMessage());
                        }
                        this.cancel();
                        return;
                    }
                    if (attempts >= 12) {
                        getLogger().severe("Impossible de charger les primes : la BDD reste inaccessible.");
                        this.cancel();
                    }
                }
            }.runTaskTimerAsynchronously(this, 20L * 5, 20L * 10);
        }
        this.privateChestCommand = new PrivateChestCommand(this);
        this.pasdicService = new fr.cantale.plugin.factions.pasdic.PasdicService(this);
        this.pasdicCommand = new PasdicCommand(this);
        this.vanishCommand = new VanishCommand(this.moderationCommand.getVanishManager());
        this.permissionManager = new PermissionManager(this);
        this.rankManager = new RankManager(this);
        this.welcomeCommand = new fr.cantale.plugin.commands.WelcomeCommand(this);
        this.tagManager = new fr.cantale.plugin.tag.TagManager(this);
        this.teleportDelayManager = new fr.cantale.plugin.teleport.TeleportDelayManager(this);
        this.tpaManager = new fr.cantale.plugin.teleport.TpaManager(this);
        this.uiManager = new UIManager(this);
        this.customItemManager = new CustomItemManager();
        this.crateManager = new fr.cantale.plugin.crate.CrateManager(this);
        this.legendaryTicketManager = new fr.cantale.plugin.crate.LegendaryTicketManager(this);
        this.fortifiedChunkDAO = new fr.cantale.plugin.database.FortifiedChunkDAO(this);
        this.shopManager = new fr.cantale.plugin.shop.ShopManager(this);
        this.voteDAO = new fr.cantale.plugin.vote.VoteDAO(this);
        this.voteRewardManager = new fr.cantale.plugin.vote.VoteRewardManager(this);
        this.voteListener = new fr.cantale.plugin.vote.VoteListener(this);
        this.serverOptimizer = new ServerOptimizer(this);
        this.serverOptimizer.startTasks();
        this.mobStackManager = new fr.cantale.plugin.optimization.MobStackManager(this);
        this.mobStackManager.start();
        this.itemMergeManager = new fr.cantale.plugin.optimization.ItemMergeManager(this);
        this.itemMergeManager.start();
        this.spawnerManager = new fr.cantale.plugin.spawners.SpawnerManager(this);
        this.spawnerManager.start();
        this.performanceGovernor = new fr.cantale.plugin.optimization.PerformanceGovernor(this);
        this.performanceGovernor.start();
        saveResource("quests.yml", false);
        saveResource("collections.yml", false);
        fr.cantale.plugin.quests.QuestConfig questConfig = new fr.cantale.plugin.quests.QuestConfig(this);
        questConfig.load();
        fr.cantale.plugin.quests.QuestDAO questDAO = new fr.cantale.plugin.quests.QuestDAO(this);
        fr.cantale.plugin.quests.SeasonManager seasonManager = new fr.cantale.plugin.quests.SeasonManager(this, questConfig);
        this.questEngine = new fr.cantale.plugin.quests.QuestEngine(this, questConfig, questDAO, seasonManager);
        fr.cantale.plugin.collections.CollectionConfig collectionConfig = new fr.cantale.plugin.collections.CollectionConfig(this);
        collectionConfig.load();
        this.collectionManager = new fr.cantale.plugin.collections.CollectionManager(
                this, collectionConfig, new fr.cantale.plugin.collections.CollectionDAO(this));
        this.antiCheatManager = new fr.cantale.plugin.anticheat.AntiCheatManager(this);
        this.combatTagManager = new fr.cantale.plugin.combat.CombatTagManager(this);
        this.combattantManager = new fr.cantale.plugin.combattant.CombattantManager(this);
        this.playerLockManager = new fr.cantale.plugin.moderation.PlayerLockManager(this);

        // Bot FAQ
        saveResource("faq.yml", false);
        migrateLegacyFaqIfNeeded();
        this.faqCore = new fr.cantale.plugin.chatbot.faq.FaqCore(this);

        // Systèmes d'événements (chat reactions, faction events, weekly key)
        saveResource("events.yml", false);
        this.eventSystemsManager = new fr.cantale.plugin.events.EventSystemsManager(this);
        this.rotatingBossBarManager = new fr.cantale.plugin.ui.bossbar.RotatingBossBarManager(this);

        // Démarrer le bot Discord (envoie le message de startup automatiquement une fois connecté)
        DiscordConfig discordConfig = new DiscordConfig(this);
        this.discordBot = new DiscordBot(this, discordConfig, faqCore);
        this.discordBot.start();

        registerCommands();
        registerListeners();
        registerPluginMessageChannels();

        // Démarrer ClearLag (tick/seconde, clear toutes les 3 minutes, countdown dès T-30s)
        this.clearLagTask = new ClearLagTask(this);
        this.clearLagTask.runTaskTimer(this, 20L, 20L);

        // Démarrer AFK check (toutes les minutes)
        new AfkCheckTask(this, afkListener).runTaskTimer(this, 20L * 60, 20L * 60);

        // Sync playtime → BDD (toutes les 5 min) pour le site / classements
        new fr.cantale.plugin.tasks.PlaytimeSyncTask(this)
                .runTaskTimer(this, 20L * 60, 20L * 60 * 5);

        // Démarrer Taxe de territoire (tous les jours = 24 heures)
        new TerritoryTaxTask(this).runTaskTimer(this, 20L * 60 * 5, 20L * 60 * 60 * 24);

        // Démarrer taxe du mode secret (intervalle configuré, par défaut 20 min)
        int secretIntervalMinutes = configManager.getSecretChargeIntervalMinutes();
        new SecretTaxTask(this).runTaskTimer(this, 20L * 60 * 2, 20L * 60 * secretIntervalMinutes);

        // Démarrer Wanted Tracker (toutes les 5 min pour palier 5M+)
        new fr.cantale.plugin.discord.tasks.WantedTrackerTask(this).schedule();
        getServer().getScheduler().runTaskTimer(this, () -> {
            if (subscriptionManager != null) {
                subscriptionManager.tickOnline();
            }
        }, 20L * 20, 20L * 20);

        // Démarrer les planificateurs d'événements
        this.eventSystemsManager.start();
        this.questEngine.start();
        this.collectionManager.start();

        // BossBar infos joueur (rotation)
        this.rotatingBossBarManager.start();

        // Statut serveur pour le site web (upsert server_status toutes les 60s, asynchrone)
        this.serverStatusTask = new fr.cantale.plugin.web.ServerStatusTask(this);
        this.serverStatusTask.start();

        // Bridge faction du site web (consomme web_faction_actions toutes les 15s, asynchrone)
        this.webFactionBridge = new fr.cantale.plugin.web.WebFactionBridge(this);
        this.webFactionBridge.start();

        // Pont site : Redis Pub/Sub. Les tables outbox/actions restent l'archive, sans SELECT périodique.
        this.webChatBridge = new fr.cantale.plugin.web.WebChatBridge(this);
        this.webChatBridge.start();

        this.webAdminBridge = new fr.cantale.plugin.web.WebAdminBridge(this);
        this.webAdminBridge.start();
        if (redisCache != null) {
            redisCache.startPubSub((channel, message) -> {
                String origin = fr.cantale.plugin.web.RedisBridgeMessages.serverIdOf(message);
                var action = fr.cantale.plugin.web.RedisRelayPolicy.accept(channel, origin, getConfigManager().getServerId());
                if (action == fr.cantale.plugin.web.RedisRelayPolicy.Action.RELAY_CHAT && webChatBridge != null) {
                    webChatBridge.onRedisMessage(message);
                } else if (action == fr.cantale.plugin.web.RedisRelayPolicy.Action.RELAY_CROSS_CHAT && webChatBridge != null) {
                    webChatBridge.onCrossServerChat(message);
                } else if (action == fr.cantale.plugin.web.RedisRelayPolicy.Action.ADMIN && webAdminBridge != null) {
                    webAdminBridge.onRedisMessage(message);
                }
            });
        }

        getLogger().info("Cantale v" + getDescription().getVersion() + " activé avec succès !");
    }

    @Override
    public void onDisable() {
        if (clientMapBridge != null) {
            // Désenregistre le canal cantale:map et oublie les clients du mod
            clientMapBridge.shutdown();
        }
        if (mapUI != null) {
            // Flush le cache terrain sur disque + stoppe les tâches carte
            mapUI.shutdown();
        }
        if (statioLytrasService != null) {
            statioLytrasService.stop();
        }
        if (collectionManager != null) {
            collectionManager.stop();
        }
        if (questEngine != null) {
            questEngine.stop();
        }
        if (performanceGovernor != null) {
            // Restaure distances de base et cadences nominales avant l'arrêt des managers
            performanceGovernor.shutdown();
        }
        if (spawnerManager != null) {
            spawnerManager.stop();
        }
        if (mobStackManager != null) {
            mobStackManager.stop();
        }
        if (itemMergeManager != null) {
            itemMergeManager.stop();
        }
        if (webAdminBridge != null) {
            webAdminBridge.stop();
        }
        if (webChatBridge != null) {
            webChatBridge.stop();
        }
        if (webFactionBridge != null) {
            webFactionBridge.stop();
        }
        if (serverStatusTask != null) {
            serverStatusTask.stop();
        }
        if (rotatingBossBarManager != null) {
            rotatingBossBarManager.stop();
        }
        if (eventSystemsManager != null) {
            eventSystemsManager.stop();
        }
        if (discordBot != null && discordBot.isConnected()) {
            discordBot.sendServerStatus("🛑 **Le serveur Minecraft s'arrête...**", "#ED4245",
                "Le serveur Cantale redémarre ou s'arrête. À bientôt !", true);
            discordBot.stop();
        } else if (discordBot != null) {
            discordBot.stop();
        }
        if (asyncTaskManager != null) {
            asyncTaskManager.shutdown();
        }
        if (wantedPingTask != null) {
            wantedPingTask.stop();
        }
        if (minigameManager != null) {
            minigameManager.stop();
        }
        if (kothController != null) {
            kothController.stop();
        }
        if (resourceMaintainer != null) {
            resourceMaintainer.stop();
        }
        if (siegeManager != null) {
            siegeManager.stop();
        }
        if (redisCache != null) {
            redisCache.shutdown();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (antiCheatManager != null) {
            antiCheatManager.shutdown();
        }
        if (tpaManager != null) {
            tpaManager.shutdown();
        }
        if (voteListener != null) {
            voteListener.shutdown();
        }
        if (actionLogger != null) {
            actionLogger.shutdown();
        }
        unregisterPluginMessageChannels();
        getLogger().info("Cantale désactivé.");
    }

    private void registerCommands() {
        getCommand("cantale").setExecutor(new CantaleCommand(this));
        fr.cantale.plugin.commands.GuideCommand guideCommand = new fr.cantale.plugin.commands.GuideCommand(this);
        getCommand("guide").setExecutor(guideCommand);
        getCommand("guide").setTabCompleter(guideCommand);
        getCommand("admin").setExecutor(adminCommand);
        getCommand("dropvie").setExecutor(new LifeCommand(this));
        getCommand("givevie").setExecutor(new LifeCommand(this));
        getCommand("addlife").setExecutor(new LifeCommand(this));
        getCommand("removelife").setExecutor(new LifeCommand(this));
        FactionCommand factionCommand = new FactionCommand(this);
        getCommand("r").setExecutor(factionCommand);
        getCommand("r").setTabCompleter(factionCommand);
        getCommand("rhome").setExecutor(new fr.cantale.plugin.commands.KingdomHomeCommand(this, factionCommand));
        getCommand("raid").setExecutor(new fr.cantale.plugin.commands.RaidCommand(this));
        getCommand("rc").setExecutor(new fr.cantale.plugin.commands.FactionChatCommand(this, factionCommand));
        getCommand("ah").setExecutor(new AuctionCommand(this));
        getCommand("trade").setExecutor(new TradeCommand(this));
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.trade.TradeListener(this), this);
        getCommand("customitem").setExecutor(new CustomItemCommand(this, customItemManager));
        getCommand("home").setExecutor(new HomeCommand(this));
        fr.cantale.plugin.commands.AdminHomeCommand adminHomeCommand = new fr.cantale.plugin.commands.AdminHomeCommand(this);
        getCommand("adminhome").setExecutor(adminHomeCommand);
        getCommand("adminhome").setTabCompleter(adminHomeCommand);
        fr.cantale.plugin.commands.AdminEcCommand adminEcCommand = new fr.cantale.plugin.commands.AdminEcCommand(this);
        getCommand("adminec").setExecutor(adminEcCommand);
        getCommand("adminec").setTabCompleter(adminEcCommand);
        fr.cantale.plugin.commands.AdminPcCommand adminPcCommand = new fr.cantale.plugin.commands.AdminPcCommand(this);
        getCommand("adminpc").setExecutor(adminPcCommand);
        getCommand("adminpc").setTabCompleter(adminPcCommand);
        getCommand("warp").setExecutor(new WarpCommand(this));
        FwCommand fwCommand = new FwCommand(this);
        getCommand("rw").setExecutor(fwCommand);
        getCommand("rw").setTabCompleter(fwCommand);
        getCommand("spawn").setExecutor(spawnCommand);
        getCommand("rtp").setExecutor(rtpCommand);
        fr.cantale.plugin.commands.MondesCommand mondesCommand = new fr.cantale.plugin.commands.MondesCommand(this);
        getCommand("mondes").setExecutor(mondesCommand);
        getCommand("mondes").setTabCompleter(mondesCommand);
        fr.cantale.plugin.commands.TpaCommand tpaCommand = new fr.cantale.plugin.commands.TpaCommand(this);
        getCommand("tpa").setExecutor(tpaCommand);
        getCommand("tpa").setTabCompleter(tpaCommand);
        getCommand("tpahere").setExecutor(tpaCommand);
        getCommand("tpahere").setTabCompleter(tpaCommand);
        getCommand("tpyes").setExecutor(tpaCommand);
        getCommand("tpno").setExecutor(tpaCommand);
        getCommand("moderation").setExecutor(moderationCommand);
        getCommand("vanish").setExecutor(vanishCommand);
        getCommand("modhelp").setExecutor(new ModHelpCommand(this));

        fr.cantale.plugin.commands.CombattantCommand combattantCmd = new fr.cantale.plugin.commands.CombattantCommand(this);
        getCommand("combattant").setExecutor(combattantCmd);
        getCommand("combattant").setTabCompleter(combattantCmd);

        fr.cantale.plugin.commands.LockCommand lockCmd = new fr.cantale.plugin.commands.LockCommand(this);
        getCommand("lock").setExecutor(lockCmd);
        getCommand("lock").setTabCompleter(lockCmd);

        fr.cantale.plugin.commands.AdminInvCommand adminInvCmd = new fr.cantale.plugin.commands.AdminInvCommand(this);
        getCommand("admininv").setExecutor(adminInvCmd);
        getCommand("admininv").setTabCompleter(adminInvCmd);
        getCommand("wanted").setExecutor(wantedCommand);
        getCommand("wanted").setTabCompleter(wantedCommand);
        getCommand("pc").setExecutor(privateChestCommand);
        getCommand("pasdic").setExecutor(pasdicCommand);
        getCommand("pay").setExecutor(new PayCommand(this));
        getCommand("balance").setExecutor(new BalanceCommand(this));
        getCommand("perm").setExecutor(new PermissionCommand(this));
        getCommand("unbanip").setExecutor(new UnbanIpCommand(this));
        LeaderboardCommand leaderboardCommand = new LeaderboardCommand(this);
        getCommand("leaderboard").setExecutor(leaderboardCommand);
        getCommand("leaderboard").setTabCompleter(leaderboardCommand);
        LastDeathCommand lastDeathCommand = new LastDeathCommand(this);
        getCommand("lastdeath").setExecutor(lastDeathCommand);
        getCommand("lastdeath").setTabCompleter(lastDeathCommand);
        getCommand("optimize").setExecutor(new OptimizeCommand(this));
        // La commande /carte n'existe plus (retirée du plugin.yml) : la carte est
        // fournie par le mod client. MapCommand reste dans le code, dormant.
        getCommand("rank").setExecutor(new RankCommand(this));
        getCommand("ec").setExecutor(new EnderChestCommand(this));
        getCommand("pc2").setExecutor(new Pc2Command(this));
        getCommand("pc3").setExecutor(new Pc2Command(this));
        getCommand("day").setExecutor(new DayCommand(this));
        getCommand("daily").setExecutor(new fr.cantale.plugin.commands.DailyCommand(this));
        getCommand("prestige").setExecutor(new fr.cantale.plugin.commands.PrestigeCommand(this));
        fr.cantale.plugin.commands.SellCommand sellCommand = new fr.cantale.plugin.commands.SellCommand(this);
        getCommand("sell").setExecutor(sellCommand);
        getCommand("sell").setTabCompleter(sellCommand);
        getCommand("boutique").setExecutor(new fr.cantale.plugin.commands.BoutiqueCommand(this));
        fr.cantale.plugin.commands.KingdomShopCommand kingdomShopCommand = new fr.cantale.plugin.commands.KingdomShopCommand(this);
        getCommand("rshop").setExecutor(kingdomShopCommand);
        getCommand("rshop").setTabCompleter(kingdomShopCommand);
        getCommand("couronnes").setExecutor(new fr.cantale.plugin.commands.CouronnesCommand(this));
        fr.cantale.plugin.commands.ChunkProtectCommand chunkProtectCommand = new fr.cantale.plugin.commands.ChunkProtectCommand(this);
        getCommand("chunkprotect").setExecutor(chunkProtectCommand);
        getCommand("chunkprotect").setTabCompleter(chunkProtectCommand);
        fr.cantale.plugin.commands.NpcCommand npcCommand = new fr.cantale.plugin.commands.NpcCommand(this);
        getCommand("npc").setExecutor(npcCommand);
        getCommand("npc").setTabCompleter(npcCommand);
        fr.cantale.plugin.commands.LangCommand langCommand = new fr.cantale.plugin.commands.LangCommand(this);
        getCommand("lang").setExecutor(langCommand);
        getCommand("lang").setTabCompleter(langCommand);
        fr.cantale.plugin.commands.PassCommand passCommand = new fr.cantale.plugin.commands.PassCommand(this);
        getCommand("pass").setExecutor(passCommand);
        getCommand("pass").setTabCompleter(passCommand);
        getCommand("bvn").setExecutor(welcomeCommand);
        fr.cantale.plugin.commands.ParrainCommand parrainCommand = new fr.cantale.plugin.commands.ParrainCommand(this);
        getCommand("parrain").setExecutor(parrainCommand);
        getCommand("parrain").setTabCompleter(parrainCommand);
        fr.cantale.plugin.commands.CrateCommand crateCommand = new fr.cantale.plugin.commands.CrateCommand(this);
        getCommand("crate").setExecutor(crateCommand);
        getCommand("crate").setTabCompleter(crateCommand);
        fr.cantale.plugin.spawners.SpawnerCommand spawnerCommand =
                new fr.cantale.plugin.spawners.SpawnerCommand(this);
        getCommand("spawner").setExecutor(spawnerCommand);
        getCommand("spawner").setTabCompleter(spawnerCommand);
        fr.cantale.plugin.commands.QuetesCommand quetesCommand = new fr.cantale.plugin.commands.QuetesCommand(this);
        getCommand("quetes").setExecutor(quetesCommand);
        getCommand("quetes").setTabCompleter(quetesCommand);
        getCommand("quete").setExecutor(quetesCommand);
        getCommand("quete").setTabCompleter(quetesCommand);
        getCommand("collections").setExecutor(new fr.cantale.plugin.commands.CollectionsCommand(this));
        fr.cantale.plugin.commands.SaisonCommand saisonCommand = new fr.cantale.plugin.commands.SaisonCommand(this);
        getCommand("saison").setExecutor(saisonCommand);
        getCommand("saison").setTabCompleter(saisonCommand);
        getCommand("profile").setExecutor(new ProfileCommand(this));
        getCommand("listemorts").setExecutor(new ListCommand(this));
        getCommand("vote").setExecutor(new fr.cantale.plugin.commands.VoteCommand(this));
        getCommand("vote").setTabCompleter(new fr.cantale.plugin.commands.VoteCommand(this));
        getCommand("web").setExecutor(new fr.cantale.plugin.commands.WebCommand(this));
        getCommand("web").setTabCompleter(new fr.cantale.plugin.commands.WebCommand(this));
        getCommand("link").setExecutor(new fr.cantale.plugin.commands.LinkCommand(this));
        fr.cantale.plugin.commands.UnlinkCommand unlinkCommand = new fr.cantale.plugin.commands.UnlinkCommand(this);
        getCommand("unlink").setExecutor(unlinkCommand);
        getCommand("unlink").setTabCompleter(unlinkCommand);
        fr.cantale.plugin.commands.ForceUnlinkCommand forceUnlinkCommand = new fr.cantale.plugin.commands.ForceUnlinkCommand(this);
        getCommand("forceunlink").setExecutor(forceUnlinkCommand);
        getCommand("forceunlink").setTabCompleter(forceUnlinkCommand);
        fr.cantale.plugin.commands.LinkForceCommand linkForceCommand = new fr.cantale.plugin.commands.LinkForceCommand(this);
        getCommand("linkforce").setExecutor(linkForceCommand);
        getCommand("linkforce").setTabCompleter(linkForceCommand);
        fr.cantale.plugin.commands.EventsCommand eventsCommand = new EventsCommand(this);
        getCommand("events").setExecutor(eventsCommand);
        getCommand("events").setTabCompleter(eventsCommand);
        fr.cantale.plugin.commands.WarAdminCommand warAdminCommand = new fr.cantale.plugin.commands.WarAdminCommand(this);
        getCommand("waradmin").setExecutor(warAdminCommand);
        getCommand("waradmin").setTabCompleter(warAdminCommand);
        fr.cantale.plugin.commands.JuryCommand juryCommand = new fr.cantale.plugin.commands.JuryCommand(this);
        getCommand("jury").setExecutor(juryCommand);
        getCommand("jury").setTabCompleter(juryCommand);
        getCommand("tag").setExecutor(new fr.cantale.plugin.tag.TagCommand(this));
        getCommand("tag").setTabCompleter(new fr.cantale.plugin.tag.TagCommand(this));
        getCommand("discord").setExecutor(new fr.cantale.plugin.commands.DiscordCommand(this));
        getCommand("discord").setTabCompleter(new fr.cantale.plugin.commands.DiscordCommand(this));
        getCommand("say").setExecutor(new fr.cantale.plugin.commands.OwnerSayCommand(this));
        getCommand("anticheat").setExecutor(new fr.cantale.plugin.anticheat.AntiCheatCommand(this.antiCheatManager));
        getCommand("anticheat").setTabCompleter(new fr.cantale.plugin.anticheat.AntiCheatCommand(this.antiCheatManager));
        fr.cantale.plugin.commands.FaqCommand faqCommand = new fr.cantale.plugin.commands.FaqCommand(this, faqCore);
        getCommand("faq").setExecutor(faqCommand);
        getCommand("faq").setTabCompleter(faqCommand);
        getCommand("shop").setExecutor(new fr.cantale.plugin.commands.ShopCommand(this));
        getCommand("shop").setTabCompleter(new fr.cantale.plugin.commands.ShopCommand(this));
        getCommand("recolte").setExecutor(new fr.cantale.plugin.commands.RecolteCommand(this));
        getCommand("feed").setExecutor(new fr.cantale.plugin.commands.FeedCommand(this));
        getCommand("hat").setExecutor(new fr.cantale.plugin.commands.HatCommand(this));
        getCommand("workbench").setExecutor(new fr.cantale.plugin.commands.WorkbenchCommand(this));
        this.flyCommand = new fr.cantale.plugin.commands.FlyCommand(this);
        getCommand("fly").setExecutor(flyCommand);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.FlyListener(this, flyCommand), this);
        getServer().getPluginManager().registerEvents(statioLytrasService, this);
        statioLytrasService.start();
        getCommand("db").setExecutor(new fr.cantale.plugin.commands.DbCommand(this));
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(adminBypassManager, this);
        rankPermissionBridge = new fr.cantale.plugin.rank.RankPermissionBridge(this);
        getServer().getPluginManager().registerEvents(rankPermissionBridge, this);
        getServer().getPluginManager().registerEvents(new ClaimListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.npc.HubNpcListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.world.WorldRulesListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.skills.SkillEffectListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.WarpProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new ResourcePackStatusListener(this), this);
        getServer().getPluginManager().registerEvents(new ChatListener(this), this);
        getServer().getPluginManager().registerEvents(afkListener, this);
        getServer().getPluginManager().registerEvents(new CustomItemListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.moderation.ModerationListener(moderationCommand.getMuteManager(), moderationCommand.getVanishManager()), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.SanctionRelayListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.ConnectionPriorityListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.GoatAuraListener(this), this);
        if (combattantManager != null) {
            getServer().getPluginManager().registerEvents(combattantManager, this);
        }
        if (playerLockManager != null) {
            getServer().getPluginManager().registerEvents(playerLockManager, this);
        }
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.LifeItemListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.TotemBlockListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.HopperLimitListener(this), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.DeathLootProtectListener(this), this);
        if (deathLootListener != null) {
            getServer().getPluginManager().registerEvents(deathLootListener, this);
        }
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.events.MinigameListener(this), this);
        if (siegeKitListener != null) {
            getServer().getPluginManager().registerEvents(siegeKitListener, this);
        }
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.listeners.WitherSkullDropListener(), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.custom.RuneFortificationListener(this), this);
        getServer().getPluginManager().registerEvents(new MapIntegrationListener(this), this);
        // Raccourci minimap (clic droit / F) : uniquement si le module carte in-game est actif
        if (mapUI != null) {
            getServer().getPluginManager().registerEvents(new fr.cantale.plugin.ui.map.MinimapHotkeyListener(this), this);
        }
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.optimization.VillagerSpawnBlocker(this), this);
        getServer().getPluginManager().registerEvents(
                new fr.cantale.plugin.optimization.MobStackListener(this, mobStackManager), this);
        getServer().getPluginManager().registerEvents(itemMergeManager, this);
        getServer().getPluginManager().registerEvents(
                new fr.cantale.plugin.spawners.SpawnerListener(this, spawnerManager), this);
        getServer().getPluginManager().registerEvents(
                new fr.cantale.plugin.quests.QuestTrackListener(this), this);
        // Vote system : enregistre PlayerJoinEvent + tente de cabler VotifierEvent par réflexion
        getServer().getPluginManager().registerEvents(voteListener, this);
        boolean votifierOk = voteListener.tryRegisterVotifier();
        if (votifierOk) {
            getLogger().info("[Vote] Système de vote activé avec Votifier (Top-Serveurs). Sites 2 et 3 = API.");
        } else {
            getLogger().warning("[Vote] Votifier non détecté — Top-Serveurs silencieux. "
                    + "Serveur-Prive / ServeurListe récompensent via API. Voir docs/Votes.md.");
        }
        getServer().getPluginManager().registerEvents(teleportDelayManager, this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.privatechest.PrivateChestListener(this, privateChestCommand.getChestService()), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.rshop.KingdomShopListener(this), this);
        getServer().getPluginManager().registerEvents(this.kingdomShopChat, this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.crate.CrateListener(this, crateManager), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.chatbot.FaqChatListener(this, faqCore), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.combat.CombatTagListener(this, combatTagManager), this);
        getServer().getPluginManager().registerEvents(new fr.cantale.plugin.custom.GardeArmorListener(this), this);
        if (eventSystemsManager != null) {
            getServer().getPluginManager().registerEvents(
                    new fr.cantale.plugin.events.ChatReactionListener(eventSystemsManager.getChatReactionManager()), this);
            getServer().getPluginManager().registerEvents(
                    new fr.cantale.plugin.events.FactionEventListener(eventSystemsManager.getFactionEventManager()), this);
        }
        if (rotatingBossBarManager != null) {
            getServer().getPluginManager().registerEvents(rotatingBossBarManager, this);
        }
    }

    private void registerPluginMessageChannels() {
        String[] outgoing = {
            "journeymap:common",
            "xaerominimap:main",
            "voxelmap:main"
        };
        for (String channel : outgoing) {
            try {
                getServer().getMessenger().registerOutgoingPluginChannel(this, channel);
            } catch (Exception e) {
                getLogger().warning("[PluginMessage] Impossible d'enregistrer le canal " + channel + ": " + e.getMessage());
            }
        }
    }

    private void unregisterPluginMessageChannels() {
        String[] outgoing = {
            "journeymap:common",
            "xaerominimap:main",
            "voxelmap:main"
        };
        for (String channel : outgoing) {
            try {
                getServer().getMessenger().unregisterOutgoingPluginChannel(this, channel);
            } catch (Exception ignored) {
            }
        }
    }

    public static CantalePlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public fr.cantale.plugin.lang.MessageService messages() {
        return messages;
    }

    public fr.cantale.plugin.cosmetics.SeasonPassService getSeasonPass() {
        return seasonPass;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public FactionManager getFactionManager() {
        return factionManager;
    }

    public fr.cantale.plugin.factions.AdminBypassManager getAdminBypassManager() {
        return adminBypassManager;
    }

    public fr.cantale.plugin.rank.RankPermissionBridge getRankPermissionBridge() {
        return rankPermissionBridge;
    }

    public fr.cantale.plugin.factions.pasdic.PasdicService getPasdicService() {
        return pasdicService;
    }

    public LifeManager getLifeManager() {
        return lifeManager;
    }

    public fr.cantale.plugin.prestige.PrestigeManager getPrestigeManager() {
        return prestigeManager;
    }

    public fr.cantale.plugin.economy.CouronnesManager getCouronnesManager() {
        return couronnesManager;
    }

    public fr.cantale.plugin.rank.SubscriptionManager getSubscriptionManager() {
        return subscriptionManager;
    }

    public fr.cantale.plugin.shop.CustomShopService getCustomShopService() {
        return customShopService;
    }

    public fr.cantale.plugin.custom.StatioLytrasService getStatioLytrasService() {
        return statioLytrasService;
    }

    public fr.cantale.plugin.commands.FlyCommand getFlyCommand() {
        return flyCommand;
    }

    public fr.cantale.plugin.rshop.KingdomShopManager getKingdomShopManager() {
        return kingdomShopManager;
    }

    public fr.cantale.plugin.rshop.KingdomShopChat getKingdomShopChat() {
        return kingdomShopChat;
    }

    public fr.cantale.plugin.factions.permissions.FactionPermissionManager getFactionPermissionManager() {
        return factionPermissionManager;
    }

    public fr.cantale.plugin.factions.HeritageChunkDAO getHeritageChunkDAO() {
        return heritageChunkDAO;
    }

    public EconomyManager getEconomyManager() {
        return economyManager;
    }

    public AuctionManager getAuctionManager() {
        return auctionManager;
    }

    public MapUI getMapUI() {
        return mapUI;
    }

    public fr.cantale.plugin.map.ClientMapBridge getClientMapBridge() {
        return clientMapBridge;
    }

    public SpawnProtection getSpawnProtection() {
        return spawnProtection;
    }

    public ActionLogger getActionLogger() {
        return actionLogger;
    }

    public ChunkLoader getChunkLoader() {
        return chunkLoader;
    }

    public ServerOptimizer getServerOptimizer() {
        return serverOptimizer;
    }

    public fr.cantale.plugin.optimization.PerformanceGovernor getPerformanceGovernor() {
        return performanceGovernor;
    }

    public fr.cantale.plugin.optimization.MobStackManager getMobStackManager() {
        return mobStackManager;
    }

    public fr.cantale.plugin.optimization.ItemMergeManager getItemMergeManager() {
        return itemMergeManager;
    }

    public PermissionManager getPermissionManager() {
        return permissionManager;
    }

    public AsyncTaskManager getAsyncTaskManager() {
        return asyncTaskManager;
    }

    public TutorialManager getTutorialManager() {
        return tutorialManager;
    }

    public NPCManager getNPCManager() {
        return npcManager;
    }

    public DiplomacyManager getDiplomatieManager() {
        return diplomacyManager;
    }

    public fr.cantale.plugin.listeners.DeathLootListener getDeathLootListener() {
        return deathLootListener;
    }

    public fr.cantale.plugin.diplomacy.CasusBelliManager getCasusBelliManager() {
        return casusBelliManager;
    }

    public fr.cantale.plugin.siege.KingdomHeartManager getKingdomHeartManager() {
        return kingdomHeartManager;
    }

    public fr.cantale.plugin.siege.SiegeKitListener getSiegeKitListener() {
        return siegeKitListener;
    }

    public fr.cantale.plugin.leaderboard.KingdomRankingManager getKingdomRankingManager() {
        return kingdomRankingManager;
    }

    public fr.cantale.plugin.season.SeasonSoftResetService getSeasonSoftResetService() {
        return seasonSoftResetService;
    }

    public RedisCache getRedisCache() {
        return redisCache;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public TradeManager getTradeManager() {
        return tradeManager;
    }

    public BankManager getBankManager() {
        return bankManager;
    }

    public fr.cantale.plugin.database.FactionDAO getFactionDAO() {
        return new fr.cantale.plugin.database.FactionDAO(this);
    }

    public fr.cantale.plugin.factions.secret.SecretTaxManager getSecretTaxManager() {
        return secretTaxManager;
    }

    public fr.cantale.plugin.factions.raid.RaidManager getRaidManager() {
        return raidManager;
    }

    public fr.cantale.plugin.siege.SiegeManager getSiegeManager() {
        return siegeManager;
    }

    public fr.cantale.plugin.skills.SkillService getSkillService() {
        return skillService;
    }

    public fr.cantale.plugin.discord.DiscordLinkService getDiscordLinkService() {
        return discordLinkService;
    }

    public HomeManager getHomeManager() {
        return homeManager;
    }

    public WarpManager getWarpManager() {
        return warpManager;
    }

    public FWarpManager getFWarpManager() {
        return fWarpManager;
    }

    public fr.cantale.plugin.factions.FactionWarpManager getFactionWarpManager() {
        return factionWarpManager;
    }

    public ModerationCommand getModerationCommand() {
        return moderationCommand;
    }

    public fr.cantale.plugin.database.PlayerDAO getPlayerDAO() {
        return new fr.cantale.plugin.database.PlayerDAO(this);
    }

    public fr.cantale.plugin.commands.WelcomeCommand getWelcomeCommand() {
        return welcomeCommand;
    }

    public UIManager getUIManager() {
        return uiManager;
    }

    public RankManager getRankManager() {
        return rankManager;
    }

    public fr.cantale.plugin.shop.ShopManager getShopManager() {
        return shopManager;
    }

    public fr.cantale.plugin.events.EventSystemsManager getEventSystemsManager() {
        return eventSystemsManager;
    }

    public fr.cantale.plugin.events.FactionEventManager getFactionEventManager() {
        return eventSystemsManager != null ? eventSystemsManager.getFactionEventManager() : null;
    }

    public CustomItemManager getCustomItemManager() {
        return customItemManager;
    }

    public fr.cantale.plugin.crate.CrateManager getCrateManager() {
        return crateManager;
    }

    public fr.cantale.plugin.crate.LegendaryTicketManager getLegendaryTicketManager() {
        return legendaryTicketManager;
    }

    public fr.cantale.plugin.privatechest.PrivateChestService getPrivateChestService() {
        return privateChestCommand.getChestService();
    }

    public fr.cantale.plugin.database.FortifiedChunkDAO getFortifiedChunkDAO() {
        return fortifiedChunkDAO;
    }

    public fr.cantale.plugin.vote.VoteDAO getVoteDAO() {
        return voteDAO;
    }

    public fr.cantale.plugin.vote.VoteRewardManager getVoteRewardManager() {
        return voteRewardManager;
    }

    public fr.cantale.plugin.vote.VoteListener getVoteListener() {
        return voteListener;
    }

    public SerialKillerManager getSerialKillerManager() {
        return new SerialKillerManager(this);
    }

    public DiscordBot getDiscordBot() {
        return discordBot;
    }

    public fr.cantale.plugin.chatbot.faq.FaqCore getFaqCore() {
        return faqCore;
    }

    public fr.cantale.plugin.wanted.WantedManager getWantedManager() {
        return wantedCommand != null ? wantedCommand.getWantedManager() : null;
    }

    public fr.cantale.plugin.tag.TagManager getTagManager() {
        return tagManager;
    }

    public fr.cantale.plugin.tasks.ClearLagTask getClearLagTask() {
        return clearLagTask;
    }

    public fr.cantale.plugin.teleport.TpaManager getTpaManager() {
        return tpaManager;
    }

    public fr.cantale.plugin.teleport.TeleportDelayManager getTeleportDelayManager() {
        return teleportDelayManager;
    }

    public fr.cantale.plugin.anticheat.AntiCheatManager getAntiCheatManager() {
        return antiCheatManager;
    }

    public fr.cantale.plugin.combat.CombatTagManager getCombatTagManager() {
        return combatTagManager;
    }

    public fr.cantale.plugin.ui.bossbar.RotatingBossBarManager getRotatingBossBarManager() {
        return rotatingBossBarManager;
    }

    public fr.cantale.plugin.spawners.SpawnerManager getSpawnerManager() {
        return spawnerManager;
    }

    public fr.cantale.plugin.quests.QuestEngine getQuestEngine() {
        return questEngine;
    }

    public fr.cantale.plugin.collections.CollectionManager getCollectionManager() {
        return collectionManager;
    }

    public fr.cantale.plugin.combattant.CombattantManager getCombattantManager() {
        return combattantManager;
    }

    public fr.cantale.plugin.events.MinigameManager getMinigameManager() {
        return minigameManager;
    }

    public fr.cantale.plugin.world.KothController getKothController() {
        return kothController;
    }

    public fr.cantale.plugin.wanted.WantedPingTask getWantedPingTask() {
        return wantedPingTask;
    }

    public fr.cantale.plugin.discord.DiscordRelay getDiscordRelay() {
        return discordRelay;
    }

    public fr.cantale.plugin.moderation.SanctionRelay getSanctionRelay() {
        return sanctionRelay;
    }

    public fr.cantale.plugin.moderation.PlayerLockManager getPlayerLockManager() {
        return playerLockManager;
    }

    /**
     * {@code saveResource(..., false)} ne remplace pas un faq.yml live déjà présent.
     * Si le fichier data n'a pas l'identité S1, l'ancien est copié à côté puis remplacé
     * par la ressource du jar. Aucun fichier n'est supprimé.
     */
    private void migrateLegacyFaqIfNeeded() {
        java.io.File faqFile = new java.io.File(getDataFolder(), "faq.yml");
        if (!faqFile.exists()) {
            return;
        }
        try {
            String text = java.nio.file.Files.readString(faqFile.toPath());
            if (text.contains("play.cantale.world") && text.contains("Identité Saison 1")) {
                return;
            }
            java.io.File backup = new java.io.File(getDataFolder(), "faq.yml.pre-s1");
            if (!backup.exists()) {
                java.nio.file.Files.copy(faqFile.toPath(), backup.toPath());
            }
            saveResource("faq.yml", true);
            getLogger().info("[FAQ] faq.yml live migré vers l'identité Saison 1. Copie : faq.yml.pre-s1");
        } catch (java.io.IOException e) {
            getLogger().warning("[FAQ] Migration faq.yml impossible : " + e.getMessage());
        }
    }
}