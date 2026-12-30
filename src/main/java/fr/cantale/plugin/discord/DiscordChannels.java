package fr.cantale.plugin.discord;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;

public final class DiscordChannels {
    private DiscordChannels() {}

    public static boolean eligible(TextChannel ch, DiscordConfig config) {
        if (ch == null || ch.getGuild().getIdLong() != config.getGuildId()) return false;
        long id = ch.getIdLong();
        if (id == config.getAntiBotChannelId() || id == config.getVerificationChannelId()
                || id == config.getCountingChannelId() || id == config.getModLogsChannelId()
                || id == config.getMcFactionsChannelId() || ch.getName().startsWith("legendary-")
                || (ch.getTopic() != null && ch.getTopic().startsWith("ticket:"))) return false;
        var guild = ch.getGuild();
        var verified = guild.getRoleById(config.getVerifiedRoleId());
        return guild.getPublicRole().hasPermission(ch, Permission.VIEW_CHANNEL)
                || (verified != null && verified.hasPermission(ch, Permission.VIEW_CHANNEL));
    }

    public static boolean staffOnly(TextChannel ch, DiscordConfig config) {
        if (ch == null || ch.getGuild().getIdLong() != config.getGuildId() || !ch.canTalk()) return false;
        var everyone = ch.getPermissionOverride(ch.getGuild().getPublicRole());
        if (everyone == null || !everyone.getDenied().contains(Permission.VIEW_CHANNEL)) return false;
        boolean staff = false;
        for (var override : ch.getPermissionOverrides()) {
            if (!override.getAllowed().contains(Permission.VIEW_CHANNEL)) continue;
            if (override.isMemberOverride() && override.getIdLong() == ch.getGuild().getSelfMember().getIdLong()) continue;
            if (!override.isRoleOverride() || !config.getStaffRoleIds().contains(override.getIdLong())) return false;
            staff = true;
        }
        return staff;
    }
}
