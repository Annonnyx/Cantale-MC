package fr.cantale.plugin.chatbot;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.Bukkit;

/**
 * Adaptateur Minecraft du bot FAQ.
 * Écoute le chat, détecte les questions et répond en privé.
 */
public class FaqChatListener {

    private final CantalePlugin plugin;
    private final FaqCore faqCore;

    public FaqChatListener(CantalePlugin plugin, FaqCore faqCore) {
        this.plugin = plugin;
        this.faqCore = faqCore;
    }

    public void onPublicChat(Player player, String message) {
        String author = player.getUniqueId().toString();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            var reply = faqCore.automatic(message, author, null);
            if (reply == null) return;
            try {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    boolean delivered = false;
                    try {
                        if (!player.isOnline() || !faqCore.current(reply)) return;
                        String prefix = plugin.getConfigManager().getMessagePrefix();
                        String response = ChatColor.translateAlternateColorCodes('&', prefix + reply.entry().getResponse());
                        if (reply.broadcast()) Bukkit.broadcastMessage(response);
                        else player.sendMessage(response);
                        delivered = true;
                    } finally {
                        faqCore.finish(reply, delivered);
                    }
                });
            } catch (RuntimeException error) {
                faqCore.finish(reply, false);
                throw error;
            }
        });
    }
}
