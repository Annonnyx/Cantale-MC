package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Boutique Couronnes : distincte du shop Cantox. Paiements réels désactivés.
 */
public final class BoutiqueCommand implements CommandExecutor {

    private final CantalePlugin plugin;

    public BoutiqueCommand(CantalePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cCommande réservée aux joueurs.");
            return true;
        }
        if(args.length==0){
            plugin.getUIManager().getNavigationManager().openUI(player,
                    new fr.cantale.plugin.ui.inventory.BraiseShopUI(plugin,player));
            return true;
        }
        int crowns = plugin.getCouronnesManager() == null ? 0
                : plugin.getCouronnesManager().getBalance(player.getUniqueId());
        player.sendMessage("§8[§6Couronnes§8] §7Solde : §d" + crowns + " Couronnes");
        player.sendMessage("§8[§6Couronnes§8] §7La boutique cosmétique est sur §ehttps://cantale.world/boutique");
        player.sendMessage("§8[§6Couronnes§8] §7Paliers : Commun 10 · Rare 45 · Épique 250 · Mythique 1 000 · Légendaire ticket d'or.");
        player.sendMessage("§8[§6Couronnes§8] §7Les Cantox ne se vendent jamais. Les Couronnes ne deviennent jamais des Cantox.");
        if (args.length >= 1 && (args[0].equalsIgnoreCase("custom") || args[0].equalsIgnoreCase("items"))) {
            plugin.getUIManager().getNavigationManager()
                    .openUI(player, new fr.cantale.plugin.ui.inventory.CustomShopUI(plugin, player));
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("ticket")) {
            plugin.getDiscordRelay().goldTicket(player.getName(), sent ->
                    org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!player.isOnline()) return;
                        player.sendMessage(sent ? "§aDemande de ticket d’or transmise au staff."
                                : "§eDemande non confirmée. Ouvre un ticket privé Discord, motif Ticket d’or boutique.");
                    }));
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("qol")) {
            buyQol(player);
            return true;
        }
        if (args.length >= 1 && args[0].equalsIgnoreCase("roulette")) {
            showRoulette(player);
            return true;
        }
        player.sendMessage("§8[§6Couronnes§8] §7Légendaire : §e/boutique ticket");
        player.sendMessage("§8[§6Couronnes§8] §7Abonnement QoL 30 jours : §e/boutique qol §7(250 Couronnes).");
        player.sendMessage("§8[§6Couronnes§8] §7Roulette hebdo : §e/boutique roulette §7puis §ehttps://cantale.world/boutique");
        player.sendMessage("§8[§6Couronnes§8] §7Items custom : §e/boutique custom §7ou §e/shop custom");
        player.sendMessage("§8[§6Couronnes§8] §7Abonnements : Aventurier 2,99 € · VIP 5,99 € · GOAT 13,99 € / mois. Paiement bientôt.");
        return true;
    }

    private void showRoulette(Player player) {
        var subs = plugin.getSubscriptionManager();
        int allowed = subs == null ? 1 : subs.spinsAllowed(player.getUniqueId());
        int used = subs == null ? 0 : subs.spinsUsed(player.getUniqueId());
        player.sendMessage("§8[§6Roulette§8] §7Semaine en cours : §e" + used + "§7/§e" + allowed + " §7lancers.");
        player.sendMessage("§8[§6Roulette§8] §7Joue sur §ehttps://cantale.world/boutique §7avec ton compte lié.");
        player.sendMessage("§8[§6Roulette§8] §7Lots : Couronnes, cosmétiques, grades temporaires. Jamais de Cantox.");
        if (subs != null) {
            subs.deliverPendingRoulette(player);
        }
    }

    private void buyQol(Player player) {
        if (plugin.getCouronnesManager() == null) {
            player.sendMessage("§cCouronnes indisponibles.");
            return;
        }
        int cost = plugin.getConfig().getInt("couronnes.qol-cost", 250);
        int days = plugin.getConfig().getInt("couronnes.qol-days", 30);
        if(cost<=0 || days<=0)return;
        long now=System.currentTimeMillis()/1000L;
        try(var conn=plugin.getDatabaseManager().getConnection()){
            if(conn==null)throw new java.sql.SQLException("Base indisponible");
            try(var ps=conn.prepareStatement("""
                UPDATE players SET couronnes=couronnes-?,
                  qol_until=(CASE WHEN qol_until>? THEN qol_until ELSE ? END)+?
                WHERE uuid=? AND couronnes>=?
                """)){
                ps.setInt(1,cost);ps.setLong(2,now);ps.setLong(3,now);ps.setLong(4,days*86400L);
                ps.setString(5,player.getUniqueId().toString());ps.setInt(6,cost);
                if(ps.executeUpdate()!=1){player.sendMessage("§cSolde insuffisant.");return;}
            }
        }catch(java.sql.SQLException ex){player.sendMessage("§cAchat non confirmé.");return;}
        player.sendMessage("§8[§6Couronnes§8] §aAbonnement QoL actif " + days + " jours (−" + cost + " Couronnes).");
    }
}
