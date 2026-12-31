package fr.cantale.plugin.combattant;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.inventory.ItemStack;

import java.sql.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Modifications sur le thread Paper. Les commandes manipulent uniquement l'arène sélectionnée. */
public final class CombattantManager {
    final CantalePlugin plugin;
    final NamespacedKey receipt;
    private final Map<String,Arena> arenas = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<String,ArenaRound> rounds = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Map<UUID,String> enrolled = new ConcurrentHashMap<>();
    private final Set<UUID> transfers = new HashSet<>();
    private final Set<UUID> eliminated = new HashSet<>();
    private boolean ready;

    public CombattantManager(CantalePlugin plugin) {
        this.plugin = plugin;
        receipt = new NamespacedKey(plugin,"combattant_inventory_v1");
        if (!load()) new BukkitRunnable() {
            @Override public void run() { if (load()) cancel(); }
        }.runTaskTimer(plugin,200L,600L);
    }

    private boolean load() {
        try (var db = database()) {
            arenas.putAll(ArenaStore.load(db));
            ready = true;
            return true;
        } catch (Exception e) {
            plugin.getLogger().severe("[Arène] Chargement impossible · " + e.getMessage());
            return false;
        }
    }

    private Connection database() throws SQLException {
        var db = plugin.getDatabaseManager().getConnection();
        if (db == null) throw new SQLException("Base indisponible");
        return db;
    }

    public Collection<Arena> arenas() { return List.copyOf(arenas.values()); }
    public Arena get(String name) { return name == null ? null : arenas.get(name); }

    public void save(Arena arena, boolean create) {
        if (!ready) throw new IllegalStateException("Base indisponible.");
        Arena old = get(arena.name());
        if (create && old != null) throw new IllegalArgumentException("Nom déjà pris.");
        if (!create && old == null) throw new IllegalArgumentException("Arène inconnue.");
        if (old != null && !round(old).members.isEmpty()) throw new IllegalStateException("Vide d’abord l’arène.");
        if (create) {
            World world=Bukkit.getWorld(arena.world());
            if (world == null || inside(arena,world.getSpawnLocation()))
                throw new IllegalArgumentException("La fosse doit laisser le spawn du monde accessible.");
            for (var warp : plugin.getWarpManager().getWarps())
                if (inside(arena,warp.getLocation()))
                    throw new IllegalArgumentException("Déplace le warp "+warp.getName()+" dans les tribunes avant la création.");
        }
        for (Arena other : arenas.values())
            if (other != old && other.overlaps(arena)) throw new IllegalArgumentException("Chevauchement avec " + other.name());
        try (var db = database()) {
            if (!ArenaStore.save(db,arena,create)) throw new SQLException();
            arenas.put(arena.name(),arena);
        } catch (SQLException e) { throw new IllegalStateException("Enregistrement de l’arène refusé.",e); }
    }

    public void delete(Arena a) {
        if (!round(a).members.isEmpty()) throw new IllegalStateException("Vide d’abord l’arène.");
        try (var db = database()) {
            if (!ArenaStore.remove(db,a.name())) throw new SQLException();
            arenas.remove(a.name());
            rounds.remove(a.name());
        } catch (SQLException e) { throw new IllegalStateException("Suppression refusée.",e); }
    }

    ArenaRound round(Arena a) { return rounds.computeIfAbsent(a.name(),key -> new ArenaRound()); }
    public boolean isCombattant(UUID id) { return id != null && enrolled.containsKey(id); }
    public Arena membership(Player p) { return get(enrolled.get(p.getUniqueId())); }
    public boolean protectedAt(Location loc) { return zone(loc) != null; }
    public boolean inPit(Location loc) { return inside(zone(loc),loc); }

    Arena zone(Location loc) {
        if (loc == null || !loc.isWorldLoaded()) return null;
        for (Arena a : arenas.values())
            if (a.world().equals(loc.getWorld().getUID()) && a.audience().contains(loc.getX(),loc.getY(),loc.getZ())) return a;
        return null;
    }

    boolean inside(Arena a,Location loc) {
        return a != null && loc != null && loc.isWorldLoaded() && a.world().equals(loc.getWorld().getUID())
                && a.pit().contains(loc.getX(),loc.getY(),loc.getZ());
    }

    public boolean fighting(Player p) {
        Arena a = membership(p);
        return a != null && round(a).live() && !eliminated.contains(p.getUniqueId()) && inside(a,p.getLocation());
    }

    public boolean allowed(Player from,Player to) {
        Arena a = membership(from);
        return a != null && a == membership(to) && round(a).canHit(from.getUniqueId(),to.getUniqueId(),
                fighting(from) && fighting(to));
    }

    boolean transferring(Player p) { return transfers.contains(p.getUniqueId()); }

    private boolean teleport(Player p, Location destination) {
        transfers.add(p.getUniqueId());
        try { return p.teleport(destination); }
        finally { transfers.remove(p.getUniqueId()); }
    }

    private void validate(Arena arena,Player player) {
        UUID id = player.getUniqueId();
        if (isCombattant(id) || player.getPersistentDataContainer().has(receipt))
            throw new IllegalStateException(player.getName() + " est déjà inscrit ou en attente de restauration.");
        if (!player.isOnline() || player.isDead() || player.isInsideVehicle() || !player.getPassengers().isEmpty()
                || player.getGameMode()!=GameMode.SURVIVAL || player.isGliding() || player.isSleeping()
                || (plugin.getCrateManager()!=null && plugin.getCrateManager().isOpening(player))
                || plugin.getTradeManager().hasActiveTrade(id) || plugin.getCombatTagManager().isInCombat(player)
                || (plugin.getMinigameManager()!=null && plugin.getMinigameManager().isInEvent(id))
                || (plugin.getPlayerLockManager()!=null && plugin.getPlayerLockManager().isLocked(id)))
            throw new IllegalStateException(player.getName()+" est indisponible. Survie, hors combat et hors échange requises.");
        if (zone(player.getLocation()) != arena || inside(arena,player.getLocation()))
            throw new IllegalStateException(player.getName()+" doit se trouver dans les tribunes, hors de la fosse.");
        if (!player.getWorld().getPVP()) throw new IllegalStateException("Le PvP est désactivé dans ce monde.");
    }

    private Location spawn(Arena a, String team) {
        World world = Bukkit.getWorld(a.world());
        if (world == null) throw new IllegalStateException("Monde indisponible.");
        var point = a.spawns().getOrDefault(team,a.spawns().get("solo"));
        if (point == null) throw new IllegalStateException("Place-toi dans la fosse puis /arene spawn solo ou /arene spawn <équipe>.");
        Location dest = FighterState.location(world,point);
        if (!dest.getBlock().isPassable() || !dest.clone().add(0,1,0).getBlock().isPassable()
                || !dest.clone().subtract(0,1,0).getBlock().getType().isSolid()
                || dest.getBlock().isLiquid() || !world.getWorldBorder().isInside(dest))
            throw new IllegalStateException("Départ obstrué, liquide, hors bordure ou sans sol.");
        return dest;
    }

    public void add(Arena a,List<Player> players,String team) {
        var r = round(a);
        if (!r.open()) throw new IllegalStateException("Effectif verrouillé.");
        if (!team.isEmpty() && !Arena.valid(team)) throw new IllegalArgumentException("Nom d’équipe invalide.");
        Location dest = spawn(a,team);
        for (Player p : players) validate(a,p);
        List<Player> added = new ArrayList<>();
        try {
            for (Player p : players) {
                plugin.getTeleportDelayManager().cancelPending(p);
                p.closeInventory();
                if (!p.getItemOnCursor().getType().isAir()) throw new IllegalStateException("Libère le curseur de " + p.getName());
                FighterState.save(p,receipt);
                UUID id = p.getUniqueId();
                added.add(p);
                enrolled.put(id,a.name());
                r.register(id,team);
                p.getInventory().clear();
                FighterState.cleanse(p);
                heal(p);
                if (!teleport(p,dest) || !inside(a,p.getLocation())) throw new IllegalStateException("Téléportation refusée.");
                p.sendMessage("§6"+a.name()+" §7· "+(team.isEmpty() ? "Solo" : "Équipe "+team)+" · En attente du départ.");
            }
        } catch (RuntimeException e) {
            for (Player p : added) leave(p,false);
            throw new IllegalStateException("Inscription annulée. " + e.getMessage(),e);
        }
    }

    public void assign(Arena a,List<Player> players,String team) {
        if (!round(a).open()) throw new IllegalStateException("Effectif verrouillé.");
        if (players.stream().allMatch(p -> !isCombattant(p.getUniqueId()))) { add(a,players,team); return; }
        if (players.stream().anyMatch(p -> membership(p)!=a))
            throw new IllegalStateException("Inscris les nouveaux joueurs séparément.");
        Location dest = spawn(a,team);
        var origins = new LinkedHashMap<Player,Location>();
        for (Player p : players) {
            origins.put(p,p.getLocation());
            if (!teleport(p,dest) || !inside(a,p.getLocation())) {
                origins.forEach(this::teleport);
                throw new IllegalStateException("Changement d’équipe refusé.");
            }
        }
        for (Player p : players) round(a).register(p.getUniqueId(),team);
    }

    public void friendlyFire(Arena a,boolean enabled) { round(a).friendlyFire(enabled); }

    public void start(Arena a,int seconds) {
        var r = round(a);
        for (var id : r.members.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p == null || !inside(a,p.getLocation()) || !p.getWorld().getPVP() || eliminated.contains(id))
                throw new IllegalStateException("Vérifie les participants et le PvP du monde.");
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (inside(a,p.getLocation()) && membership(p)!=a)
                throw new IllegalStateException(p.getName()+" doit quitter la fosse avant le départ.");
        }
        int token = r.start(seconds);
        announce(a,seconds==0 ? "Combat !" : "Départ dans "+seconds+" s");
        if (seconds == 0) return;
        new BukkitRunnable() {
            @Override public void run() {
                if (rounds.get(a.name())!=r) { cancel(); return; }
                int left = r.tick(token);
                if (left<=0) cancel();
                if (left==0) announce(a,"Combat !");
                else if (left>0 && (left<=5 || left%10==0)) announce(a,"Départ dans "+left+" s");
            }
        }.runTaskTimer(plugin,20,20);
    }

    private void announce(Arena a,String message) {
        for (Player p : Bukkit.getOnlinePlayers()) if (zone(p.getLocation())==a)
            p.sendMessage("§8[§6"+a.name()+"§8] §e"+message);
    }

    public void freeze(Arena a) {
        round(a).pause();
        announce(a,round(a).frozen() ? "Pause. Combat et déplacements bloqués." : "Préparation.");
    }

    private static void heal(Player p) {
        p.setHealth(FighterState.maximum(p));
        p.setFoodLevel(20);
        p.setSaturation(20);
        p.setFireTicks(0);
    }

    public void equip(Arena a, boolean kit) {
        if (round(a).members.isEmpty()) throw new IllegalStateException("Aucun combattant.");
        if (kit && a.kit()==null) throw new IllegalStateException("Enregistre le kit avec /combattant kit save.");
        if (round(a).live()) throw new IllegalStateException("Mets la manche en pause avant cette action.");
        for (var id : round(a).members.keySet()) {
            Player p = Bukkit.getPlayer(id);
            if (p==null) continue;
            if (kit) {
                p.closeInventory();
                p.setItemOnCursor(null);
                p.getInventory().setContents(FighterState.decode(a.kit()));
            } else heal(p);
        }
    }

    public void saveKit(Arena a,Player staff) {
        if (isCombattant(staff.getUniqueId())) throw new IllegalStateException("Quitte la manche avant de copier un kit.");
        for (ItemStack item : staff.getInventory().getContents()) {
            if (item == null || item.getType().isAir()) continue;
            if ((plugin.getCrateManager()!=null && plugin.getCrateManager().isCrateItem(item))
                    || (plugin.getCustomItemManager()!=null && plugin.getCustomItemManager().isCustomItem(item)))
                throw new IllegalArgumentException("Retire les caisses et objets spéciaux avant d’enregistrer le kit.");
        }
        save(a.withKit(FighterState.encode(staff)),false);
    }

    public String status(Arena a) {
        var r = round(a);
        var names = new ArrayList<String>();
        r.members.forEach((id,team) -> {
            Player p = Bukkit.getPlayer(id);
            names.add((p==null ? "hors ligne" : p.getName()) + " ("+(team.isEmpty() ? "solo" : team)+")");
        });
        return a.name()+" · "+r.phase()+" · tirs alliés "+(r.friendlyFire()?"oui":"non")+" · "+names.size()
                +" inscrit(s) "+String.join(", ",names);
    }

    void markEliminated(Player p) {
        if (!eliminated.add(p.getUniqueId())) return;
        Arena a = membership(p);
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (a != null && membership(p)==a && eliminated.contains(p.getUniqueId())) {
                announce(a,p.getName()+" est éliminé.");
                leave(p,true);
            }
        });
    }

    public void leave(Player player,boolean checkEnd) {
        UUID id = player.getUniqueId();
        Arena a = membership(player);
        if (a == null) return;
        var r = round(a);
        r.members.remove(id);
        enrolled.remove(id);
        eliminated.remove(id);
        recover(player);
        if (checkEnd) resolve(a,r);
    }

    public void remove(Arena a,List<Player> targets) {
        ArenaRound r=round(a);
        for (var p : targets) leave(p,false);
        resolve(a,r);
    }

    private void resolve(Arena a,ArenaRound r) {
        if (r.finished()) {
            // Si deux coups fatals tombent sur le même tick, attendre les deux sorties avant de proclamer un vainqueur.
            if (r.members.keySet().stream().anyMatch(eliminated::contains)) return;
            String winner = "Aucun vainqueur.";
            if (!r.members.isEmpty()) {
                var member = r.members.entrySet().iterator().next();
                var p = Bukkit.getPlayer(member.getKey());
                winner = !member.getValue().isEmpty() ? "Victoire de l’équipe "+member.getValue()+" !"
                        : "Victoire de "+(p==null?"l’adversaire":p.getName())+" !";
            }
            announce(a,winner);
            clear(a);
        } else if (r.members.isEmpty()) rounds.remove(a.name());
    }

    void recover(Player player) {
        if (!player.getPersistentDataContainer().has(receipt)) return;
        try {
            Location home = FighterState.restore(player,receipt);
            if (inPit(home) || !home.getBlock().isPassable() || !home.clone().add(0,1,0).getBlock().isPassable())
                home = home.getWorld().getSpawnLocation();
            if (!teleport(player,home)) player.sendMessage("§cRetour refusé. Utilise /spawn.");
            player.saveData();
            player.sendMessage("§aFin du mode combattant. Inventaire restitué.");
        } catch (RuntimeException failure) {
            plugin.getLogger().severe("[Arène] Restauration impossible pour "+player.getUniqueId()+" · "+failure);
            if (player.getPersistentDataContainer().has(receipt) && player.isOnline())
                player.kickPlayer("Restauration d’arène en attente. Contacte un administrateur.");
        }
    }

    public void clear(Arena a) {
        var r = round(a);
        for (UUID id : List.copyOf(r.members.keySet())) {
            Player p = Bukkit.getPlayer(id);
            if (p!=null) leave(p,false);
            else { enrolled.remove(id); eliminated.remove(id); }
        }
        rounds.remove(a.name());
    }

    public void shutdown() {
        for (Arena a : arenas.values()) clear(a);
    }
}
