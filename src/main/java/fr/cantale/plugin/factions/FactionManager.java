package fr.cantale.plugin.factions;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import fr.cantale.plugin.database.FactionPowerRepository;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.database.FactionDAO;
import fr.cantale.plugin.factions.permissions.FactionPermission;

public class FactionManager {

    /**
     * Pouvoir de base à la création (starter), indépendant des membres.
     * Une faction neuve avec son chef seul = {@code BASE_CREATION_POWER + POWER_PER_MEMBER} (65).
     */
    public static final int BASE_CREATION_POWER = 60;

    /** Bonus flat par membre : +5 à l'arrivée, -5 au départ (plancher 0). */
    public static final int POWER_PER_MEMBER = 5;

    /** Longueur min/max du nom de faction (création + renommage). */
    public static final int NAME_MIN_LENGTH = 3;
    public static final int NAME_MAX_LENGTH = 16;

    /** Lettres (unicode), chiffres, underscore, tiret — mêmes règles create/rename. */
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}0-9_\\-]{" + NAME_MIN_LENGTH + "," + NAME_MAX_LENGTH + "}$");

    /** Sentinelle « pas de faction » — ConcurrentHashMap ne peut pas stocker null (comme FortifiedChunkDAO -1). */
    private static final int NO_FACTION = -1;
    /** Sentinelle wilderness : getClaimAt doit mémoriser l'absence, pas re-SQL à chaque lookup. */
    private static final Claim WILDERNESS_SENTINEL = new Claim(-1, "__wilderness__", 0, 0);

    private final CantalePlugin plugin;
    private final FactionDAO factionDAO;
    private final Map<Integer, Faction> loadedFactions;
    private final Map<UUID, Integer> playerFactionCache;
    private final Map<String, Claim> claimCache;
    private final Map<UUID, Boolean> autoClaimEnabled;

    public FactionManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.factionDAO = new FactionDAO(plugin);
        this.loadedFactions = new ConcurrentHashMap<>();
        this.playerFactionCache = new ConcurrentHashMap<>();
        this.claimCache = new ConcurrentHashMap<>();
        this.autoClaimEnabled = new ConcurrentHashMap<>();
    }

    /**
     * Valide un nom de faction (création / renommage).
     * @return message d'erreur FR, ou {@code null} si OK
     */
    public String validateFactionName(String name) {
        if (name == null || name.isBlank()) {
            return "faction.name.empty";
        }
        if (name.length() < NAME_MIN_LENGTH || name.length() > NAME_MAX_LENGTH) {
            return "faction.name.length\u001f" + NAME_MIN_LENGTH + "\u001f" + NAME_MAX_LENGTH;
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            return "faction.name.charset";
        }
        return null;
    }

    /**
     * Génère un tag unique (4 car. max) à partir du nom — même algo que /f create.
     * {@code excludeFactionId} ignore la faction elle-même (renommage).
     */
    public String generateUniqueTag(String name, int excludeFactionId) {
        String baseTag = name.substring(0, Math.min(4, name.length())).toUpperCase();
        String tag = baseTag;
        int suffix = 1;
        while (true) {
            Faction byTag = getFactionByTag(tag);
            if (byTag == null || byTag.getId() == excludeFactionId) {
                return tag;
            }
            tag = baseTag.substring(0, Math.min(3, baseTag.length())) + suffix;
            suffix++;
        }
    }

    public Faction createFaction(String name, String tag, String description, UUID leader) {
        if (validateFactionName(name) != null) {
            return null;
        }
        if (factionDAO.getFactionByName(name) != null) {
            return null;
        }

        Faction faction = new Faction(name, tag, description, leader);
        // Base starter uniquement ; le +5 du chef est appliqué après (DAO ajoute déjà le leader
        // en membre — on ne repasse PAS par addMember pour éviter un double INSERT / double +5).
        faction.setPower(BASE_CREATION_POWER);
        int id = factionDAO.createFaction(faction);
        if (id > 0) {
            faction.setId(id);
            applyMemberPowerDelta(faction, POWER_PER_MEMBER);
            cacheFaction(faction);
            long freeSeconds = plugin.getConfigManager().getSecretFreeDaysNewFaction() * 86400L;
            faction.setSecretFreeUntil(System.currentTimeMillis() / 1000 + freeSeconds);
            saveFaction(faction);
            if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
                plugin.getDiscordBot().ensureFactionDiscordRole(fr.cantale.plugin.discord.host.PaperDiscordHost.snapshot(faction));
            }
            // Le chef rejoint une faction : resync de sa carte mod client (relations + /f spawn)
            if (plugin.getClientMapBridge() != null) {
                plugin.getClientMapBridge().onMemberFactionChanged(leader);
            }
            return faction;
        }
        return null;
    }

    /**
     * Renomme une faction : met à jour nom + tag (régénéré), DB, nametags en ligne, rôle Discord.
     * @return message d'erreur FR, ou {@code null} si succès
     */
    public String renameFaction(Faction faction, String newName) {
        if (faction == null) {
            return "Royaume introuvable.";
        }
        String validationError = validateFactionName(newName);
        if (validationError != null) {
            return validationError;
        }
        if (faction.getName().equals(newName)) {
            return "faction.name.same";
        }
        Faction existing = getFaction(newName);
        if (existing != null && existing.getId() != faction.getId()) {
            return "faction.name.taken";
        }

        String newTag = generateUniqueTag(newName, faction.getId());
        faction.setName(newName);
        faction.setTag(newTag);
        saveFaction(faction);
        refreshOnlineMemberTags(faction);

        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            plugin.getDiscordBot().renameFactionDiscordRole(fr.cantale.plugin.discord.host.PaperDiscordHost.snapshot(faction));
        }
        return null;
    }

    /** Rafraîchit préfixe chat / nametag / TAB pour tous les membres en ligne. */
    public void refreshOnlineMemberTags(Faction faction) {
        if (faction == null || plugin.getTagManager() == null) return;
        for (UUID memberUuid : faction.getMembers()) {
            Player member = Bukkit.getPlayer(memberUuid);
            if (member != null && member.isOnline()) {
                plugin.getTagManager().updatePlayerNametag(member);
            }
        }
    }

    /**
     * Ajuste le pouvoir lié aux membres (+5 join / -5 leave), persiste, et recalcule les claims
     * en cas de perte. Plancher à 0 via {@link Faction#removePower(int)}.
     */
    private void applyMemberPowerDelta(Faction faction, int delta) {
        if (delta >= 0) {
            faction.addPower(delta);
        } else {
            faction.removePower(-delta);
        }
        if (faction.getId() > 0) {
            factionDAO.updatePower(faction.getId(), faction.getPower());
        }
        if (delta < 0) {
            checkAndAdjustClaims(faction.getId());
        }
    }

    /**
     * Ajoute du pouvoir à la faction d'un joueur. Retourne true si le joueur a une faction.
     * Les pertes sont plafonnées à 0 et déclenchent un ajustement des claims.
     */
    public boolean addPowerToPlayerFaction(UUID playerUuid, int amount) {
        Faction faction = getPlayerFaction(playerUuid);
        if (faction == null) return false;

        if (amount >= 0) {
            faction.addPower(amount);
        } else {
            faction.removePower(-amount);
        }
        factionDAO.updatePower(faction.getId(), faction.getPower());

        if (amount < 0) {
            checkAndAdjustClaims(faction.getId());
        }
        return true;
    }

    /**
     * Débite {@code cost} points de pouvoir en une requête arithmétique.
     * Met à jour le cache puis le quota de claims si le palier baisse.
     */
    public boolean debitPowerAtomic(int factionId, int cost) {
        if (factionId <= 0 || cost <= 0 || plugin.getDatabaseManager() == null) {
            return false;
        }
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null || !FactionPowerRepository.debit(conn, factionId, cost)) {
                return false;
            }
            Faction faction = getFaction(factionId);
            if (faction != null) {
                faction.setPower(FactionPowerRepository.readPower(conn, factionId));
                checkAndAdjustClaims(factionId);
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur debitPowerAtomic : " + e.getMessage());
            return false;
        }
    }

    /** Recrédit le pouvoir (remboursement si le revive n'a pas pu accorder la vie). */
    public boolean creditPowerAtomic(int factionId, int amount) {
        if (factionId <= 0 || amount <= 0 || plugin.getDatabaseManager() == null) {
            return false;
        }
        try (Connection conn = plugin.getDatabaseManager().getConnection()) {
            if (conn == null || !FactionPowerRepository.credit(conn, factionId, amount)) {
                return false;
            }
            Faction faction = getFaction(factionId);
            if (faction != null) {
                faction.setPower(FactionPowerRepository.readPower(conn, factionId));
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Erreur creditPowerAtomic : " + e.getMessage());
            return false;
        }
    }

    public Faction getFaction(int id) {
        Faction cached = loadedFactions.get(id);
        if (cached != null) {
            return cached;
        }
        Faction faction = factionDAO.getFactionById(id);
        if (faction != null) {
            cacheFaction(faction);
        }
        return faction;
    }

    public Faction getFaction(String name) {
        for (Faction faction : loadedFactions.values()) {
            if (faction.getName().equalsIgnoreCase(name)) {
                return faction;
            }
        }
        Faction faction = factionDAO.getFactionByName(name);
        if (faction != null) {
            cacheFaction(faction);
        }
        return faction;
    }

    public Faction getFactionByTag(String tag) {
        for (Faction faction : loadedFactions.values()) {
            if (faction.getTag().equalsIgnoreCase(tag)) {
                return faction;
            }
        }
        Faction faction = factionDAO.getFactionByTag(tag);
        if (faction != null) {
            cacheFaction(faction);
        }
        return faction;
    }

    public Faction getPlayerFaction(UUID playerUuid) {
        Integer cachedId = playerFactionCache.get(playerUuid);
        if (cachedId != null) {
            return cachedId == NO_FACTION ? null : getFaction(cachedId);
        }

        Faction faction = factionDAO.getFactionByPlayer(playerUuid);
        if (faction != null) {
            cacheFaction(faction);
            playerFactionCache.put(playerUuid, faction.getId());
            return faction;
        }
        playerFactionCache.put(playerUuid, NO_FACTION);
        return null;
    }

    public List<Faction> getAllFactions() {
        return factionDAO.getAllFactions();
    }

    public boolean deleteFaction(int id) {
        Faction faction = getFaction(id);
        if (faction == null) return false;

        // Retirer les rôles Discord (générique + dédié) puis supprimer le rôle dédié.
        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            for (UUID member : new ArrayList<>(faction.getMembers())) {
                plugin.getDiscordBot().syncFactionRoleForPlayer(member, false);
            }
            plugin.getDiscordBot().deleteFactionDiscordRole(fr.cantale.plugin.discord.host.PaperDiscordHost.snapshot(faction));
        }

        // Supprimer tous les claims de la faction
        for (Claim claim : new ArrayList<>(faction.getClaims())) {
            removeClaim(claim.getWorld(), claim.getChunkX(), claim.getChunkZ());
        }

        // Nettoyer les chunks fortifiés (au cas où un claim aurait été perdu sans passer par removeClaim)
        if (plugin.getFortifiedChunkDAO() != null) {
            plugin.getFortifiedChunkDAO().removeAllForFaction(id);
        }
        if (plugin.getKingdomShopManager() != null) {
            plugin.getKingdomShopManager().removeFaction(id);
        }

        // Clear cache — mémoriser l'absence (pas remove, sinon SQL à chaque lookup)
        loadedFactions.remove(id);
        for (UUID member : faction.getMembers()) {
            playerFactionCache.put(member, NO_FACTION);
        }

        return factionDAO.deleteFaction(id);
    }

    public void saveFaction(Faction faction) {
        factionDAO.updateFaction(faction);
    }

    /** Persiste l'ID du rôle Discord dédié (sans réécrire toute la faction). */
    public void saveFactionDiscordRoleId(int factionId, long discordRoleId) {
        Faction faction = loadedFactions.get(factionId);
        if (faction != null) {
            faction.setDiscordRoleId(discordRoleId);
        }
        factionDAO.updateDiscordRoleId(factionId, discordRoleId);
    }

    public boolean addMember(int factionId, UUID playerUuid, FactionRank rank) {
        Faction faction = getFaction(factionId);
        if (faction == null) return false;
        // Évite double INSERT et double +5 si déjà membre
        if (faction.isMember(playerUuid)) return false;

        factionDAO.addMember(factionId, playerUuid, rank);
        faction.addMember(playerUuid, rank);
        playerFactionCache.put(playerUuid, factionId);
        applyMemberPowerDelta(faction, POWER_PER_MEMBER);
        faction.checkPromotion();
        saveFaction(faction);

        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            plugin.getDiscordBot().syncFactionRoleForPlayer(playerUuid, true);
        }
        // Ses relations de claims changent (OWN) → resync complet de sa carte mod client
        if (plugin.getClientMapBridge() != null) {
            plugin.getClientMapBridge().onMemberFactionChanged(playerUuid);
        }
        return true;
    }

    public boolean removeMember(int factionId, UUID playerUuid) {
        Faction faction = getFaction(factionId);
        if (faction == null) return false;
        if (!faction.isMember(playerUuid)) return false;

        factionDAO.removeMember(factionId, playerUuid);
        faction.removeMember(playerUuid);
        playerFactionCache.put(playerUuid, NO_FACTION);

        if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
            plugin.getDiscordBot().syncFactionRoleForPlayer(playerUuid, false);
        }
        // Le joueur quitte sa faction : ses claims OWN redeviennent OTHER sur sa carte mod
        if (plugin.getClientMapBridge() != null) {
            plugin.getClientMapBridge().onMemberFactionChanged(playerUuid);
        }

        // Si c'était le dernier membre, détruire la faction (pas besoin de -5 / claims)
        if (faction.getMembers().isEmpty()) {
            deleteFaction(factionId);
            return true;
        }

        applyMemberPowerDelta(faction, -POWER_PER_MEMBER);
        saveFaction(faction);
        return true;
    }

    public boolean setMemberRank(int factionId, UUID playerUuid, FactionRank rank) {
        Faction faction = getFaction(factionId);
        if (faction == null) return false;

        factionDAO.updateMemberRank(factionId, playerUuid, rank);
        faction.getMemberRanks().put(playerUuid, rank);
        return true;
    }

    /**
     * Distance minimale (en chunks, distance de Chebyshev) entre un nouveau claim
     * et les claims des autres factions. Les claims de la même faction peuvent
     * rester adjacents pour permettre l'expansion d'une base.
     */
    public static final int MIN_ENEMY_CLAIM_DISTANCE = 2;

    public boolean isTooCloseToOtherFaction(String world, int chunkX, int chunkZ, int factionId) {
        for (int dx = -MIN_ENEMY_CLAIM_DISTANCE; dx <= MIN_ENEMY_CLAIM_DISTANCE; dx++) {
            for (int dz = -MIN_ENEMY_CLAIM_DISTANCE; dz <= MIN_ENEMY_CLAIM_DISTANCE; dz++) {
                if (dx == 0 && dz == 0) continue;
                Claim claim = getClaimAt(world, chunkX + dx, chunkZ + dz);
                if (claim != null && claim.getFactionId() != factionId) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * True si la faction n'a encore aucun claim dans ce monde (premier claim du monde autorisé
     * n'importe où), ou si le chunk touche orthogonalement (N/S/E/O) un claim existant.
     * Empêche les territoires séparés / îlots déconnectés.
     */
    public boolean isAdjacentToOwnClaimOrFirst(String world, int chunkX, int chunkZ, int factionId) {
        Faction faction = getFaction(factionId);
        if (faction == null) return false;

        boolean hasClaimInWorld = false;
        for (Claim claim : faction.getClaims()) {
            if (!world.equals(claim.getWorld())) continue;
            hasClaimInWorld = true;
            int dx = Math.abs(claim.getChunkX() - chunkX);
            int dz = Math.abs(claim.getChunkZ() - chunkZ);
            // Adjacent orthogonal : partage un côté (pas seulement un coin)
            if ((dx == 1 && dz == 0) || (dx == 0 && dz == 1)) {
                return true;
            }
        }
        return !hasClaimInWorld;
    }

    /** Message après un refus. La décision elle-même est prise dans la transaction du claim. */
    public String claimRefusal(int id) {
        try(var conn=plugin.getDatabaseManager().getConnection()){
            if(conn!=null) {
                var debt=fr.cantale.plugin.database.TerritoryLedger.state(conn,id);
                if(debt!=null && debt.suspended())return "§cExpansion suspendue. Alimente la banque avant la prochaine échéance.";
            }
        } catch(java.sql.SQLException ignored){return "§cÉtat du territoire indisponible.";}
        return "§cImpossible de revendiquer ce chunk. Vérifie la carte et les limites du royaume.";
    }

    public boolean addClaim(int factionId, String world, int chunkX, int chunkZ) {
        if (!fr.cantale.plugin.world.WorldRules.claimsAllowed(world)) {
            return false;
        }
        Claim existing = getClaimAt(world, chunkX, chunkZ);
        if (existing != null) {
            return false;
        }

        // Filet de sécurité central : vaut pour /f claim, l'auto-claim et tout autre appel
        if (isTooCloseToOtherFaction(world, chunkX, chunkZ, factionId)) {
            return false;
        }
        if (!isAdjacentToOwnClaimOrFirst(world, chunkX, chunkZ, factionId)) {
            return false;
        }

        Faction faction = getFaction(factionId);
        if (faction == null) return false;

        Claim claim = new Claim(factionId, world, chunkX, chunkZ);
        if (!factionDAO.addClaim(claim)) return false;
        faction.addClaim(claim);
        claimCache.put(claim.getChunkKey(), claim);
        // Diffuser le nouveau claim aux clients du mod Cantale (delta cantale:map)
        if (plugin.getClientMapBridge() != null) {
            plugin.getClientMapBridge().onClaimAdded(faction, claim);
        }
        return true;
    }

    public boolean removeClaim(String world, int chunkX, int chunkZ) {
        Claim claim = getClaimAt(world, chunkX, chunkZ);
        if (claim == null) return false;

        if (!factionDAO.removeClaim(claim.getId())) return false;
        claimRemoved(claim);
        return true;
    }

    /** Uniquement après commit. L'instance chargée du cache peut différer de celle du royaume. */
    void claimRemoved(Claim claim) {
        String world=claim.getWorld();
        int chunkX=claim.getChunkX(), chunkZ=claim.getChunkZ();
        Faction faction=getFaction(claim.getFactionId());
        if (faction!=null) faction.getClaims().removeIf(c->c.getId()==claim.getId());
        claimCache.put(claim.getChunkKey(), WILDERNESS_SENTINEL);
        if (plugin.getKingdomShopManager() != null) {
            plugin.getKingdomShopManager().removeInChunk(world, chunkX, chunkZ);
        }

        // Une fortification ne survit pas à la perte du claim
        if (plugin.getFortifiedChunkDAO() != null) {
            plugin.getFortifiedChunkDAO().unfortifyChunk(world, chunkX, chunkZ);
        }
        // Retirer le chunk de la carte des clients du mod Cantale (delta cantale:map)
        if (plugin.getClientMapBridge() != null) {
            plugin.getClientMapBridge().onClaimRemoved(world, chunkX, chunkZ, claim.getFactionId());
        }
    }

    public Claim getClaimAt(String world, int chunkX, int chunkZ) {
        String key = world + "," + chunkX + "," + chunkZ;
        Claim cached = claimCache.get(key);
        if (cached != null) {
            return cached == WILDERNESS_SENTINEL ? null : cached;
        }
        Claim claim = factionDAO.getClaimAt(world, chunkX, chunkZ);
        claimCache.put(key, claim != null ? claim : WILDERNESS_SENTINEL);
        return claim;
    }

    public Faction getFactionAtClaim(String world, int chunkX, int chunkZ) {
        Claim claim = getClaimAt(world, chunkX, chunkZ);
        if (claim != null) {
            return getFaction(claim.getFactionId());
        }
        return null;
    }

    /**
     * Claim propriétaire du /f spawn : le chunk qui contient {@code faction.getSpawn()}.
     * Spawn non défini, ou chunk plus claimé par cette fac → false.
     * Suit {@code /f setspawn} (l'ancien chunk n'est plus spécial).
     */
    public boolean isFactionSpawnClaim(String world, int chunkX, int chunkZ) {
        Claim claim = getClaimAt(world, chunkX, chunkZ);
        if (claim == null) {
            return false;
        }
        Faction faction = getFaction(claim.getFactionId());
        return faction != null && faction.isSpawnInChunk(world, chunkX, chunkZ);
    }

    /**
     * Immunité explosions : uniquement via rune de fortification.
     * Le claim principal (/f setspawn) n'est plus protégé spécifiquement.
     */
    public boolean isExplosionImmune(String world, int chunkX, int chunkZ) {
        return plugin.getFortifiedChunkDAO() != null
                && plugin.getFortifiedChunkDAO().isFortified(world, chunkX, chunkZ);
    }

    public boolean isExplosionImmune(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }
        return isExplosionImmune(loc.getWorld().getName(), loc.getChunk().getX(), loc.getChunk().getZ());
    }

    public boolean autoClaim(UUID playerUuid, String world, int chunkX, int chunkZ) {
        // Vérifier si l'auto-claim est activé pour ce joueur
        if (!autoClaimEnabled.getOrDefault(playerUuid, false)) {
            return false;
        }

        Claim existing = getClaimAt(world, chunkX, chunkZ);
        if (existing != null) return false; // Déjà claimé

        Faction faction = getPlayerFaction(playerUuid);
        if (faction == null) return false;

        // Mêmes règles que /f claim : permission, quota de power, zone protégée
        if (!hasPermission(playerUuid, fr.cantale.plugin.factions.permissions.FactionPermission.ADD_CLAIMS)) {
            return false;
        }
        if (faction.getClaimCount() >= faction.getMaxClaims()) {
            return false;
        }

        org.bukkit.World bukkitWorld = org.bukkit.Bukkit.getWorld(world);
        if (bukkitWorld != null) {
            org.bukkit.Location center = new org.bukkit.Location(bukkitWorld, (chunkX << 4) + 8, 64, (chunkZ << 4) + 8);
            if (!plugin.getSpawnProtection().canClaim(center)) {
                return false;
            }
        }

        // La distance minimale avec les autres factions + contiguïté sont vérifiées dans addClaim
        return addClaim(faction.getId(), world, chunkX, chunkZ);
    }

    public void setAutoClaim(UUID playerUuid, boolean enabled) {
        autoClaimEnabled.put(playerUuid, enabled);
    }

    public boolean isAutoClaimEnabled(UUID playerUuid) {
        return autoClaimEnabled.getOrDefault(playerUuid, false);
    }

    public void checkAndAdjustClaims(int factionId) {
        Faction faction = getFaction(factionId);
        if (faction == null) return;

        // Même quota que /f claim (plancher de 5 claims inclus)
        int maxClaims = faction.getMaxClaims();
        int currentClaims = faction.getClaimCount();

        if (currentClaims <= maxClaims) return;

        int claimsToRemove = currentClaims - maxClaims;
        List<Claim> claimsToRemoveList = new ArrayList<>(faction.getClaims());

        // Retirer les claims les plus récents d'abord : la base historique est protégée
        claimsToRemoveList.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));

        int removed = 0;
        for (Claim claim : claimsToRemoveList) {
            if (removed >= claimsToRemove) break;
            removeClaim(claim.getWorld(), claim.getChunkX(), claim.getChunkZ());
            removed++;
        }

        plugin.getLogger().info("[Royaume] " + faction.getName() + " : " + removed
                + " claim(s) retiré(s) (quota " + currentClaims + "/" + maxClaims + ")");
    }

    public boolean hasPermission(UUID playerUuid, FactionPermission permission) {
        Faction faction = getPlayerFaction(playerUuid);
        return fr.cantale.plugin.factions.permissions.FactionPermissions.has(faction, playerUuid, permission);
    }

    private void cacheFaction(Faction faction) {
        loadedFactions.put(faction.getId(), faction);
        for (UUID member : faction.getMembers()) {
            playerFactionCache.put(member, faction.getId());
        }
        for (Claim claim : faction.getClaims()) {
            claimCache.put(claim.getChunkKey(), claim);
        }
    }

    private final Set<UUID> factionChatToggled = ConcurrentHashMap.newKeySet();

    public boolean isFactionChatToggled(UUID playerUuid) {
        return factionChatToggled.contains(playerUuid);
    }

    public boolean toggleFactionChat(UUID playerUuid) {
        if (factionChatToggled.contains(playerUuid)) {
            factionChatToggled.remove(playerUuid);
            return false;
        } else {
            factionChatToggled.add(playerUuid);
            return true;
        }
    }

    public void setFactionChatToggled(UUID playerUuid, boolean enabled) {
        if (enabled) factionChatToggled.add(playerUuid);
        else factionChatToggled.remove(playerUuid);
    }

    public void sendFactionMessage(org.bukkit.entity.Player sender, Faction faction, String message) {
        sendFactionMessage(sender.getUniqueId(), sender.getName(), faction, message, true);
    }

    /**
     * Diffuse un message de chat faction aux membres en ligne.
     * {@code logToWeb=true} pour le chat MC ; false si le pont web a déjà / va logger.
     */
    public void sendFactionMessage(
            UUID senderUuid, String senderName, Faction faction, String message, boolean logToWeb
    ) {
        if (faction == null || message == null) return;
        String name = senderName == null || senderName.isBlank() ? "Joueur" : senderName;
        String formatted = "§8[§6Royaume §e" + faction.getName() + "§8] §e" + name + " : §f" + message;
        plugin.getActionLogger().logChatMessage("[Royaume " + faction.getName() + "] " + name, message);
        for (UUID memberUuid : faction.getMembers()) {
            org.bukkit.entity.Player member = org.bukkit.Bukkit.getPlayer(memberUuid);
            if (member != null && member.isOnline()) {
                member.sendMessage(formatted);
            }
        }
        if (logToWeb) {
            fr.cantale.plugin.web.WebChatLog.append(
                    plugin, "faction", senderUuid, name, message, faction.getId());
        }
    }

    public void reload() {
        loadedFactions.clear();
        playerFactionCache.clear();
        claimCache.clear();
        factionChatToggled.clear();
    }
}
