package fr.cantale.plugin.npc;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.world.WorldTopology;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class NPCManager {

    public static final List<String> HUB_TYPES = List.of(
            "shop", "quetes", "collections", "guide", "hdv", "events", "wanted", "couronnes");

    private final CantalePlugin plugin;
    private final Map<Integer, NPC> loadedNPCs;
    private final NamespacedKey typeKey;
    private static final int NPC_PRICE = 2000000; // 2M Cantix

    public NPCManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.loadedNPCs = new HashMap<>();
        this.typeKey = new NamespacedKey(plugin, "hub_npc_type");
    }

    public NamespacedKey typeKey() {
        return typeKey;
    }

    /**
     * Achète un NPC pour un joueur
     */
    public boolean buyNPC(Player player, String name, String type, Location location) {
        UUID uuid = player.getUniqueId();
        double balance = plugin.getEconomyManager().getBalance(uuid);

        if (balance < NPC_PRICE) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', 
                "&cVous n'avez pas assez d'argent ! Prix : &6" + NPC_PRICE + " &7Cantox"));
            return false;
        }

        // Déduire l'argent
        plugin.getEconomyManager().withdraw(player, NPC_PRICE);

        // Créer le NPC
        NPC npc = new NPC(0, name, uuid.toString(), type, location, "default");
        saveNPC(npc);
        spawnNPC(npc);

        player.sendMessage(ChatColor.translateAlternateColorCodes('&', 
            "&aNPC &6" + name + " &aacheté avec succès pour &6" + NPC_PRICE + " &7Cantox !"));
        return true;
    }

    /**
     * Sauvegarde un NPC dans la base de données
     */
    private void saveNPC(NPC npc) {
        String sql = "INSERT INTO npcs (name, owner_uuid, type, world, x, y, z, yaw, pitch, skin) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setString(1, npc.getName());
            stmt.setString(2, npc.getOwnerUuid());
            stmt.setString(3, npc.getType());
            stmt.setString(4, npc.getLocation().getWorld().getName());
            stmt.setDouble(5, npc.getLocation().getX());
            stmt.setDouble(6, npc.getLocation().getY());
            stmt.setDouble(7, npc.getLocation().getZ());
            stmt.setFloat(8, npc.getLocation().getYaw());
            stmt.setFloat(9, npc.getLocation().getPitch());
            stmt.setString(10, npc.getSkin());
            
            stmt.executeUpdate();
            
            java.sql.ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                npc.setId(rs.getInt(1));
                loadedNPCs.put(npc.getId(), npc);
            }
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur saveNPC : " + e.getMessage());
        }
    }

    /**
     * Spawn un NPC dans le monde
     */
    private void spawnNPC(NPC npc) {
        Location loc = npc.getLocation();
        if (loc == null || loc.getWorld() == null) {
            plugin.getLogger().warning("NPC #" + npc.getId() + " sans monde chargé.");
            return;
        }
        if (npc.getId() <= 0) return;
        // Réutiliser les informations SQL et éliminer les anciennes copies persistantes au même point.
        despawn(npc);
        String skin = npc.getSkin();
        if (skin != null && skin.startsWith("player:") && validProfile(skin.substring(7))) {
            loc.getWorld().spawn(loc, Mannequin.class, mannequin -> {
                identify(npc, mannequin);
                mannequin.setImmovable(true);
                mannequin.setDescription(null);
                mannequin.setProfile(ResolvableProfile.resolvableProfile().name(skin.substring(7)).build());
            });
        } else {
            loc.getWorld().spawn(loc, Villager.class, villager -> {
                identify(npc, villager);
                villager.setAI(false);
                villager.setRemoveWhenFarAway(false);
                villager.setVillagerType(switch (npc.getType()) {
                    case "quetes", "events" -> Villager.Type.TAIGA;
                    case "guide" -> Villager.Type.SNOW;
                    case "shop", "couronnes" -> Villager.Type.DESERT;
                    case "hdv" -> Villager.Type.SAVANNA;
                    case "wanted" -> Villager.Type.SWAMP;
                    default -> Villager.Type.PLAINS;
                });
                villager.setProfession(switch (npc.getType()) {
                    case "quetes" -> Villager.Profession.CARTOGRAPHER;
                    case "collections" -> Villager.Profession.LIBRARIAN;
                    case "events" -> Villager.Profession.ARMORER;
                    case "wanted" -> Villager.Profession.WEAPONSMITH;
                    case "shop" -> Villager.Profession.FARMER;
                    case "hdv" -> Villager.Profession.LEATHERWORKER;
                    case "couronnes" -> Villager.Profession.CLERIC;
                    default -> Villager.Profession.FLETCHER;
                });
            });
        }
    }

    private void identify(NPC npc, LivingEntity entity) {
        entity.setInvulnerable(true);
        entity.setSilent(true);
        entity.setPersistent(true);
        entity.setCollidable(false);
        entity.setGravity(false);
        entity.setCustomNameVisible(true);
        entity.setCustomName(ChatColor.translateAlternateColorCodes('&', "&6" + npc.getName()));
        entity.getPersistentDataContainer().set(typeKey, PersistentDataType.STRING,
                npc.getType() == null ? "guide" : npc.getType().toLowerCase(Locale.ROOT));
        entity.getPersistentDataContainer().set(new NamespacedKey(plugin, "hub_npc_id"), PersistentDataType.INTEGER, npc.getId());
    }

    public static boolean validProfile(String name) {
        return name != null && name.matches("[a-zA-Z0-9_]{3,16}");
    }

    private NPC managed(Player player, int id) {
        NPC npc = loadedNPCs.get(id);
        if (npc != null && "hub".equals(npc.getOwnerUuid())) return npc;
        player.sendMessage("§cPNJ du Hub introuvable. Utilise /npc list.");
        return null;
    }

    public void skin(Player player, int id, String profile) {
        NPC npc = managed(player, id);
        if (npc == null) return;
        boolean reset = profile.equalsIgnoreCase("reset");
        if (!reset && !validProfile(profile)) {
            player.sendMessage("§cUtilise le pseudo Java d’un joueur ou reset.");
            return;
        }
        String skin = reset ? "default" : "player:" + profile;
        try (var conn = plugin.getDatabaseManager().getConnection();
             var stmt = conn.prepareStatement("UPDATE npcs SET skin=? WHERE id=? AND owner_uuid='hub'")) {
            stmt.setString(1, skin);
            stmt.setInt(2, id);
            if (stmt.executeUpdate() != 1) { player.sendMessage("§cPNJ indisponible."); return; }
            npc.setSkin(skin);
            spawnNPC(npc);
            player.sendMessage("§aApparence #" + id + " · " + (reset ? "tenue du métier" : profile));
        } catch (java.sql.SQLException e) {
            player.sendMessage("§cImpossible d’enregistrer l’apparence.");
            plugin.getLogger().warning("[PNJ] " + e.getMessage());
        }
    }

    public void ensureHubNpcs() {
        World hub = Bukkit.getWorld(WorldTopology.HUB);
        if (hub == null) {
            return;
        }
        boolean anyHub = loadedNPCs.values().stream()
                .anyMatch(npc -> npc.getLocation() != null && npc.getLocation().getWorld() != null
                        && WorldTopology.HUB.equals(npc.getLocation().getWorld().getName()));
        if (anyHub) {
            return;
        }
        Location spawn = hub.getSpawnLocation().clone().add(0.5, 0, 0.5);
        int i = 0;
        for (String type : HUB_TYPES) {
            var layout = HubLayout.position(i);
            Location loc = spawn.clone().add(layout.dx(), 0, layout.dz());
            loc.setYaw(layout.yaw());
            NPC npc = new NPC(0, displayName(type), "hub", type, loc, "default");
            saveNPC(npc);
            spawnNPC(npc);
            i++;
        }
        plugin.getLogger().info("[PNJ] PNJ de hub S1 posés.");
    }

    public boolean createHubNpc(Player player, String type, String name) {
        String normalized = type.toLowerCase(Locale.ROOT);
        if (!HUB_TYPES.contains(normalized)) {
            player.sendMessage("§8[§6PNJ§8] §cType inconnu. " + String.join(", ", HUB_TYPES));
            return false;
        }
        if (!WorldTopology.HUB.equals(player.getWorld().getName())) {
            player.sendMessage("§cPlace-toi dans le Hub.");
            return false;
        }
        NPC npc = new NPC(0, name, "hub", normalized, player.getLocation(), "default");
        saveNPC(npc);
        if (npc.getId() <= 0) { player.sendMessage("§cCréation refusée."); return false; }
        spawnNPC(npc);
        player.sendMessage("§8[§6PNJ§8] §aPNJ §e" + name + " §acréé.");
        return true;
    }

    public boolean removeNearest(Player player) {
        NPC npc = nearest(player);
        if (npc == null) {
            player.sendMessage("§8[§6PNJ§8] §cAucun PNJ proche.");
            return false;
        }
        String sql = "DELETE FROM npcs WHERE id = ?";
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, npc.getId());
            stmt.executeUpdate();
            despawn(npc);
            loadedNPCs.remove(npc.getId());
            player.sendMessage("§8[§6PNJ§8] §aPNJ retiré.");
            return true;
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur remove NPC : " + e.getMessage());
            return false;
        }
    }

    public boolean move(Player player, int id) {
        if (!WorldTopology.HUB.equals(player.getWorld().getName())) {
            player.sendMessage("§cPlace-toi au point d’arrivée dans le Hub.");
            return false;
        }
        NPC npc = id == 0 ? nearest(player) : managed(player, id);
        if (npc == null) {
            player.sendMessage("§8[§6PNJ§8] §cAucun PNJ proche.");
            return false;
        }
        String sql = "UPDATE npcs SET world = ?, x = ?, y = ?, z = ?, yaw = ?, pitch = ? WHERE id = ?";
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, player.getWorld().getName());
            stmt.setDouble(2, player.getLocation().getX());
            stmt.setDouble(3, player.getLocation().getY());
            stmt.setDouble(4, player.getLocation().getZ());
            stmt.setFloat(5, player.getLocation().getYaw());
            stmt.setFloat(6, player.getLocation().getPitch());
            stmt.setInt(7, npc.getId());
            if (stmt.executeUpdate() != 1) return false;
            despawn(npc);
            npc.setLocation(player.getLocation());
            spawnNPC(npc);
            player.sendMessage("§8[§6PNJ§8] §aPNJ déplacé.");
            return true;
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur move NPC : " + e.getMessage());
            return false;
        }
    }

    public boolean setNearestAction(Player player, String type) {
        NPC npc = nearest(player);
        if (npc == null) {
            player.sendMessage("§8[§6PNJ§8] §cAucun PNJ proche.");
            return false;
        }
        String normalized = type.toLowerCase(Locale.ROOT);
        if (!HUB_TYPES.contains(normalized)) {
            player.sendMessage("§8[§6PNJ§8] §cType inconnu.");
            return false;
        }
        String sql = "UPDATE npcs SET type = ? WHERE id = ?";
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, normalized);
            stmt.setInt(2, npc.getId());
            if (stmt.executeUpdate() != 1) return false;
            npc.setType(normalized);
            spawnNPC(npc);
            player.sendMessage("§8[§6PNJ§8] §aAction : §e" + normalized);
            return true;
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur action NPC : " + e.getMessage());
            return false;
        }
    }

    public void runAction(Player player, String type) {
        if (player == null || type == null) {
            return;
        }
        switch (type.toLowerCase(Locale.ROOT)) {
            case "shop" -> player.performCommand("shop");
            case "quetes" -> player.performCommand("quetes");
            case "collections" -> player.performCommand("collections");
            case "guide" -> player.performCommand("guide");
            case "hdv" -> player.performCommand("ah");
            case "events" -> player.performCommand("events");
            case "wanted" -> player.performCommand("wanted");
            case "couronnes" -> player.performCommand("boutique");
            default -> player.sendMessage("§8[§6PNJ§8] §7PNJ sans action.");
        }
    }

    private NPC nearest(Player player) {
        NPC best = null;
        double bestDist = 16;
        for (NPC npc : loadedNPCs.values()) {
            if (!"hub".equals(npc.getOwnerUuid()) || npc.getLocation() == null || npc.getLocation().getWorld() == null) {
                continue;
            }
            if (!npc.getLocation().getWorld().equals(player.getWorld())) {
                continue;
            }
            double dist = npc.getLocation().distanceSquared(player.getLocation());
            if (dist < bestDist) {
                bestDist = dist;
                best = npc;
            }
        }
        return best;
    }

    private void despawn(NPC npc) {
        if (npc.getLocation() == null || npc.getLocation().getWorld() == null) {
            return;
        }
        NamespacedKey idKey = new NamespacedKey(plugin, "hub_npc_id");
        for (Entity entity : npc.getLocation().getChunk().getEntities()) {
            Integer id = entity.getPersistentDataContainer().get(idKey, PersistentDataType.INTEGER);
            if (id == null) continue;
            // Une ancienne création sans clef SQL a laissé des doublons d’identifiant 0.
            // Seuls les villageois de service Cantale de ce point peuvent être repris.
            boolean legacy = id == 0 && entity instanceof Villager && "hub".equals(npc.getOwnerUuid())
                    && WorldTopology.HUB.equals(entity.getWorld().getName())
                    && entity.getPersistentDataContainer().has(typeKey, PersistentDataType.STRING)
                    && entity.getLocation().distanceSquared(npc.getLocation()) < 0.25;
            if (id == npc.getId() || legacy) {
                entity.remove();
            }
        }
    }

    private static String displayName(String type) {
        return switch (type) {
            case "shop" -> "Marchand";
            case "quetes" -> "Maître des quêtes";
            case "collections" -> "Archiviste";
            case "guide" -> "Guide";
            case "hdv" -> "Commissaire HDV";
            case "events" -> "Maître des événements";
            case "wanted" -> "Chasseur de primes";
            case "couronnes" -> "Changeur";
            default -> type;
        };
    }

    /**
     * Charge tous les NPCs depuis la base de données
     */
    public void loadNPCs() {
        String sql = "SELECT * FROM npcs";
        
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String ownerUuid = rs.getString("owner_uuid");
                String type = rs.getString("type");
                String world = rs.getString("world");
                double x = rs.getDouble("x");
                double y = rs.getDouble("y");
                double z = rs.getDouble("z");
                float yaw = rs.getFloat("yaw");
                float pitch = rs.getFloat("pitch");
                String skin = rs.getString("skin");
                
                Location loc = new Location(plugin.getServer().getWorld(world), x, y, z, yaw, pitch);
                NPC npc = new NPC(id, name, ownerUuid, type, loc, skin);
                loadedNPCs.put(id, npc);
                spawnNPC(npc);
            }
            
            plugin.getLogger().info(loadedNPCs.size() + " NPCs chargés.");
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur loadNPCs : " + e.getMessage());
            return;
        }
        ensureHubNpcs();
    }

    /**
     * Supprime un NPC
     */
    public boolean removeNPC(Player player, int npcId) {
        NPC npc = loadedNPCs.get(npcId);
        if (npc == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cNPC introuvable."));
            return false;
        }

        if (!"hub".equals(npc.getOwnerUuid()) && !npc.getOwnerUuid().equals(player.getUniqueId().toString())) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&cCe NPC ne vous appartient pas."));
            return false;
        }

        // Supprimer de la base de données
        String sql = "DELETE FROM npcs WHERE id = ?";
        try (java.sql.Connection conn = plugin.getDatabaseManager().getConnection();
             java.sql.PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, npcId);
            stmt.executeUpdate();
            
            despawn(npc);
            loadedNPCs.remove(npcId);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&aNPC supprimé avec succès."));
            return true;
        } catch (java.sql.SQLException e) {
            plugin.getLogger().severe("Erreur removeNPC : " + e.getMessage());
            return false;
        }
    }

    /**
     * Liste les NPCs d'un joueur
     */
    public List<String> hubIds() {
        return loadedNPCs.values().stream().filter(n -> "hub".equals(n.getOwnerUuid()))
                .map(NPC::getId).sorted().map(String::valueOf).toList();
    }

    public void listNPCs(Player player) {
        player.sendMessage("§6PNJ du Hub · /npc move <id> · /npc skin <id> <pseudo|reset>");
        for (var npc : loadedNPCs.values()) {
            if (!"hub".equals(npc.getOwnerUuid())) continue;
            var at = npc.getLocation();
            player.sendMessage("§e#" + npc.getId() + " " + npc.getName() + " §7· " + npc.getType() + " · "
                    + at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ() + " · " + npc.getSkin());
        }
    }

    public int getNPCPrice() {
        return NPC_PRICE;
    }
}
