package fr.cantale.plugin.discord.host;

@FunctionalInterface
public interface DiscordCancellable {
    void cancel();
}
