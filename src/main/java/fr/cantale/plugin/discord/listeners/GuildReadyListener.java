package fr.cantale.plugin.discord.listeners;

import fr.cantale.plugin.discord.DiscordConfig;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.guild.GuildReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

/**
 * Actions à effectuer quand le bot rejoint/reconnait un serveur Discord.
 */
public class GuildReadyListener extends ListenerAdapter {

    private final DiscordConfig config;
    private final VerificationListener verificationListener;

    public GuildReadyListener(DiscordConfig config, VerificationListener verificationListener) {
        this.config = config;
        this.verificationListener = verificationListener;
    }

    @Override
    public void onGuildReady(@NotNull GuildReadyEvent event) {
        Guild guild = event.getGuild();
        if (guild.getIdLong() != config.getGuildId()) return;

        verificationListener.sendVerificationPanel(guild);
        verificationListener.sendRulesPanel(guild, ok -> {
            if (!ok) java.util.logging.Logger.getLogger("Cantale").warning("[Discord] Panneau de règlement indisponible.");
        });
        new RoleSelectionListener(config).setupRoleMenu(guild, verificationListener.panels);
    }
}
