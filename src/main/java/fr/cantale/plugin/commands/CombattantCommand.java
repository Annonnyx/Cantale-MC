package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.combattant.Arena;
import fr.cantale.plugin.combattant.CombattantManager;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.*;

public final class CombattantCommand implements TabExecutor {
    private static final List<String> ARENA = List.of("pos1","pos2","create","select","public","spawn","list","info","delete");
    private static final List<String> FIGHT = List.of("add","remove","team","friendlyfire","list","kit","freeze","heal","start","clear");
    private static final String PREFIX = "§8[§6Arène§8] §7";
    private final CantalePlugin plugin;
    private final CombattantManager manager;
    private final Map<UUID,Selection> selections = new HashMap<>();

    private static final class Selection {
        Location first;
        Location second;
        String arena;

        Arena.Box box(UUID world) {
            if (first==null || second==null || !first.isWorldLoaded() || !second.isWorldLoaded()
                    || !world.equals(first.getWorld().getUID()) || !world.equals(second.getWorld().getUID()))
                throw new IllegalArgumentException("Définis /arene pos1 et /arene pos2 dans le même monde.");
            return Arena.Box.between(first.getBlockX(),first.getBlockY(),first.getBlockZ(),
                    second.getBlockX(),second.getBlockY(),second.getBlockZ());
        }
    }

    public CombattantCommand(CantalePlugin plugin) {
        this.plugin=plugin;
        manager=plugin.getCombattantManager();
    }

    private boolean admin(CommandSender sender) {
        return sender instanceof ConsoleCommandSender || (sender instanceof Player p
                && WarpCommand.adminRank(plugin.getRankManager().getRank(p)));
    }

    private static Player player(CommandSender sender) {
        if (sender instanceof Player p) return p;
        throw new IllegalArgumentException("Place-toi en jeu pour cette commande.");
    }

    private static void usage(boolean valid,String syntax) {
        if (!valid) throw new IllegalArgumentException(syntax);
    }

    private static String team(String value) {
        usage(Arena.valid(value),"Équipe de 1 à 32 lettres sans accent, chiffres, _ ou -.");
        return value.equalsIgnoreCase("solo") ? "" : value.toLowerCase(Locale.ROOT);
    }

    private static List<Player> players(String[] args,int start) {
        var list = new ArrayList<Player>();
        for (int i=start;i<args.length;i++) {
            var p = Bukkit.getPlayerExact(args[i]);
            if (p==null) throw new IllegalArgumentException("Joueur hors ligne ou inconnu · "+args[i]);
            if (!list.contains(p)) list.add(p);
        }
        if (list.isEmpty()) throw new IllegalArgumentException("Indique au moins un pseudo.");
        return list;
    }

    private Arena selected(Selection s) {
        if (s.arena==null && manager.arenas().size()==1) return manager.arenas().iterator().next();
        Arena arena = manager.get(s.arena);
        if (arena==null) throw new IllegalArgumentException("Choisis une arène avec /arene select <nom> ou crée-la avec /arene create <nom>.");
        return arena;
    }

    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if (!admin(sender)) {
            sender.sendMessage("§cAdministrateurs et propriétaires uniquement.");
            return true;
        }
        var selection = selections.computeIfAbsent(sender instanceof Player p ? p.getUniqueId() : new UUID(0,0),k -> new Selection());
        boolean arena = command.getName().equals("arene");
        if (args.length==0) {
            sender.sendMessage(arena ? "§e/arene pos1 · pos2 · create <nom> · public <nom> · select <nom> · spawn [équipe] · info · list · delete <nom> confirmer"
                    : "§e/combattant add|remove <joueurs…> · team <équipe|solo> <joueurs…> · list · kit [save] · friendlyfire on|off · heal · freeze · start [0-60] · clear");
            return true;
        }
        try {
            String result = arena ? arena(sender,selection,args) : fight(sender,selected(selection),args);
            sender.sendMessage(PREFIX+result);
            plugin.getLogger().info("[Arène] "+sender.getName()+" · "+command.getName()+" "+String.join(" ",args)+" · "+result);
        } catch (IllegalArgumentException | IllegalStateException e) {
            sender.sendMessage("§c"+e.getMessage());
        }
        return true;
    }

    private String arena(CommandSender sender,Selection s,String[] args) {
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "pos1","pos2" -> {
                usage(args.length==1,"/arene "+sub);
                Location here = player(sender).getLocation();
                if (sub.equals("pos1")) s.first=here;
                else s.second=here;
                return sub+" · "+here.getWorld().getName()+" "+here.getBlockX()+" "+here.getBlockY()+" "+here.getBlockZ();
            }
            case "list" -> {
                return manager.arenas().isEmpty() ? "Aucune arène." :
                        String.join(", ",manager.arenas().stream().map(Arena::name).toList());
            }
            case "create" -> {
                usage(args.length==2 && Arena.valid(args[1]),"/arene create <nom> · 1 à 32 lettres sans accent, chiffres, _ ou -");
                World world = player(sender).getWorld();
                if (!world.getPVP()) throw new IllegalArgumentException("Utilise un monde autorisant le PvP, par exemple la Warzone.");
                var pit = s.box(world.getUID()).withDefaultHeight();
                var a = new Arena(args[1],world.getUID(),pit,pit.expand(16),Map.of(),null);
                manager.save(a,true);
                s.arena=a.name();
                return "Arène "+s.arena+" créée et sélectionnée. Tribunes protégées sur 16 blocs autour. Place-toi dans la fosse puis /arene spawn solo.";
            }
            case "spawn" -> {
                usage(args.length<=2,"/arene spawn [équipe|solo]");
                Arena a=selected(s);
                Location loc=player(sender).getLocation();
                usage(loc.getWorld().getUID().equals(a.world()),"Place-toi dans le monde de l’arène.");
                String key = args.length==1 ? "" : team(args[1]);
                if (key.isEmpty()) key="solo";
                manager.save(a.withSpawn(key,new Arena.Point(loc.getX(),loc.getY(),loc.getZ(),loc.getYaw(),loc.getPitch())),false);
                return a.name()+" · Départ "+key+" enregistré.";
            }
            case "info","select","public","delete" -> {
                boolean delete = sub.equals("delete");
                usage(delete ? args.length==3 && args[2].equalsIgnoreCase("confirmer") :
                        args.length==2 || (sub.equals("info") && args.length==1),
                        "/arene "+sub+" <nom>"+(delete ? " confirmer" : ""));
                Arena a = args.length==1 ? selected(s) : manager.get(args[1]);
                if (a==null) throw new IllegalArgumentException("Arène inconnue.");
                if (delete) {
                    manager.delete(a);
                    selections.values().forEach(sel -> { if (a.name().equals(sel.arena)) sel.arena=null; });
                    return "Arène retirée · "+a.name();
                }
                if (sub.equals("select")) s.arena=a.name();
                if (sub.equals("public")) {
                    var box=s.box(a.world());
                    if (box.y1()==box.y2()) box=new Arena.Box(box.x1(),a.audience().y1(),box.z1(),box.x2(),a.audience().y2(),box.z2());
                    manager.save(a.withAudience(box),false);
                    return "Zone publique de "+a.name()+" mise à jour.";
                }
                return (sub.equals("select") ? "Sélection · " : "")+manager.status(a)+"\n§7Fosse "+a.pit().describe()
                        +" · Public "+a.audience().describe()+"\n§7Départs "+a.spawns().keySet()+" · Kit "+(a.kit()==null?"absent":"enregistré");
            }
            default -> throw new IllegalArgumentException("Consulte /arene.");
        }
    }

    private String fight(CommandSender sender,Arena a,String[] args) {
        String sub=args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "add" -> manager.add(a,players(args,1),"");
            case "team" -> {
                usage(args.length>=3,"/combattant team <nom|solo> <joueurs…>");
                manager.assign(a,players(args,2),team(args[1]));
            }
            case "remove" -> {
                var targets=players(args,1);
                for (Player p : targets) usage(manager.membership(p)==a,p.getName()+" ne participe pas à cette arène.");
                manager.remove(a,targets);
            }
            case "friendlyfire" -> {
                usage(args.length==2 && Set.of("on","off").contains(args[1].toLowerCase(Locale.ROOT)),
                        "/combattant friendlyfire on|off");
                manager.friendlyFire(a,args[1].equalsIgnoreCase("on"));
            }
            case "start" -> {
                usage(args.length==1 || (args.length==2 && args[1].matches("[0-9]{1,2}")),"/combattant start [0-60]");
                manager.start(a,args.length==1 ? 10 : Integer.parseInt(args[1]));
            }
            case "kit" -> {
                usage(args.length==1 || (args.length==2 && args[1].equalsIgnoreCase("save")),"/combattant kit [save]");
                if (args.length==2) {
                    manager.saveKit(a,player(sender));
                    return "Kit enregistré pour "+a.name();
                }
                manager.equip(a,true);
            }
            case "freeze","heal","clear","list" -> {
                usage(args.length==1,"/combattant "+sub);
                if (sub.equals("freeze")) manager.freeze(a);
                if (sub.equals("heal")) manager.equip(a,false);
                if (sub.equals("clear")) manager.clear(a);
            }
            default -> {
                usage(args.length==1,"Consulte /combattant.");
                var p=players(args,0).getFirst();
                if (manager.membership(p)==a) manager.leave(p,true);
                else manager.add(a,List.of(p),"");
            }
        }
        return manager.status(a);
    }

    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        if (!admin(sender) || args.length==0) return List.of();
        boolean arena=command.getName().equals("arene");
        var options=new ArrayList<String>();
        String sub=args[0].toLowerCase(Locale.ROOT);
        if (args.length==1) options.addAll(arena ? ARENA : FIGHT);
        if (arena && args.length==2 && Set.of("select","info","delete","public").contains(sub))
            manager.arenas().forEach(a -> options.add(a.name()));
        if (arena && args.length==3 && sub.equals("delete")) options.add("confirmer");
        if (args.length==2 && ((arena && sub.equals("spawn")) || (!arena && sub.equals("team"))))
            options.addAll(List.of("solo","rouge","bleu"));
        if (!arena) {
            if (args.length==2 && sub.equals("friendlyfire")) options.addAll(List.of("on","off"));
            if (args.length==2 && sub.equals("kit")) options.add("save");
            if (args.length==2 && sub.equals("start")) options.addAll(List.of("0","5","10"));
            if (args.length==1 || sub.equals("add") || sub.equals("remove") || (sub.equals("team") && args.length>=3))
                Bukkit.getOnlinePlayers().forEach(p -> options.add(p.getName()));
        }
        String prefix=args[args.length-1].toLowerCase(Locale.ROOT);
        return options.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }
}
