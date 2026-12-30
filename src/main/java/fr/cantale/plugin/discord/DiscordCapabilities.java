package fr.cantale.plugin.discord;

import com.google.gson.JsonParser;
import net.dv8tion.jda.api.entities.ApplicationInfo;
import net.dv8tion.jda.api.requests.GatewayIntent;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.logging.Logger;

/** Exécuté avant la connexion et hors du thread Paper. Les commandes restent accessibles en mode réduit. */
final class DiscordCapabilities {
    static EnumSet<GatewayIntent> intents(String token, Logger log) {
        long raw = 0;
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()) {
            var request = HttpRequest.newBuilder(URI.create("https://discord.com/api/v10/applications/@me"))
                    .timeout(Duration.ofSeconds(6)).header("Authorization", "Bot " + token)
                    .header("User-Agent", "DiscordBot (https://www.cantale.world, 1.0)").GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) throw new IllegalStateException();
            raw = JsonParser.parseString(response.body()).getAsJsonObject().get("flags").getAsLong();
        } catch (Exception failure) {
            if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
            log.warning("[Discord] Capacités non confirmées, connexion sans intentions privilégiées.");
        }
        return allowed(ApplicationInfo.Flag.fromRaw(raw));
    }

    static EnumSet<GatewayIntent> allowed(Set<ApplicationInfo.Flag> flags) {
        var intents = EnumSet.of(GatewayIntent.GUILD_MESSAGES, GatewayIntent.GUILD_MESSAGE_REACTIONS,
                GatewayIntent.GUILD_VOICE_STATES, GatewayIntent.GUILD_MODERATION,
                GatewayIntent.GUILD_EMOJIS_AND_STICKERS, GatewayIntent.SCHEDULED_EVENTS);
        if (flags.contains(ApplicationInfo.Flag.GATEWAY_GUILD_MEMBERS)
                || flags.contains(ApplicationInfo.Flag.GATEWAY_GUILD_MEMBERS_LIMITED)) intents.add(GatewayIntent.GUILD_MEMBERS);
        if (flags.contains(ApplicationInfo.Flag.GATEWAY_MESSAGE_CONTENT)
                || flags.contains(ApplicationInfo.Flag.GATEWAY_MESSAGE_CONTENT_LIMITED)) intents.add(GatewayIntent.MESSAGE_CONTENT);
        return intents;
    }
}
