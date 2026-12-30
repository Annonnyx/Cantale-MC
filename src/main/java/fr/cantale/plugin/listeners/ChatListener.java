package fr.cantale.plugin.listeners;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.tag.TagManager;
import fr.cantale.plugin.chatbot.FaqChatListener;
import org.bukkit.Bukkit;
import java.util.Set;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {

    private final CantalePlugin plugin;
    private final TagManager tagManager;
    private final FaqChatListener faq;

    public ChatListener(CantalePlugin plugin) {
        this.plugin = plugin;
        this.faq = new FaqChatListener(plugin, plugin.getFaqCore());
        this.tagManager = plugin.getTagManager();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();

        // Chat de Faction
        var factionMgr = plugin.getFactionManager();
        if (factionMgr != null && factionMgr.isFactionChatToggled(player.getUniqueId())) {
            var faction = factionMgr.getPlayerFaction(player.getUniqueId());
            if (faction != null) {
                event.setCancelled(true);
                factionMgr.sendFactionMessage(player, faction, event.getMessage());
                return;
            } else {
                factionMgr.setFactionChatToggled(player.getUniqueId(), false);
            }
        }
        
        // Construire le préfixe complet via TagManager
        // Inclut: [Faction] [Grade] [CustomTag] [Staff]
        String prefix = tagManager.getPlayerPrefix(player);

        String format = prefix + event.getFormat();
        event.setFormat(format);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void relayPublicChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (event.isCancelled()) return;
        String message = event.getMessage();
        Set<Player> recipients = Set.copyOf(event.getRecipients());
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || !recipients.containsAll(Bukkit.getOnlinePlayers())) return;
            plugin.getActionLogger().logChatMessage(player.getName(), message);
            if (plugin.getDiscordBot() != null && plugin.getDiscordBot().isConnected()) {
                plugin.getDiscordBot().sendMcMessage(player.getName(), message);
            }
            fr.cantale.plugin.web.WebChatLog.append(
                    plugin, "mc", player.getUniqueId(), player.getName(), message);
            faq.onPublicChat(player, message);
        });
    }
}
