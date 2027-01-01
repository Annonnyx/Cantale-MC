import fr.cantale.discordbot.*;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import fr.cantale.plugin.discord.*;
import fr.cantale.plugin.discord.commands.SlashCommandManager;
import fr.cantale.plugin.discord.listeners.*;
import org.bukkit.configuration.file.YamlConfiguration;
import java.nio.file.*;
import java.util.logging.Logger;

/** Banc autonome sans jeton, sans ouverture de la passerelle Discord. */
public class DiscordSmoke {
    public static void main(String[] args) throws Exception {
        if (System.getenv("CANTALE_DISCORD_TOKEN")!=null) throw new IllegalStateException("Tests sans jeton uniquement");
        var folder = Path.of(args[0]);
        var log = Logger.getLogger("recette");
        var config = new DiscordConfig(YamlConfiguration.loadConfiguration(folder.resolve("discord-bot.yml").toFile()),log,folder.toFile());
        var redis = new BotRedis(log);
        var db = new BotDatabase(log);
        var host = new StandaloneDiscordHost(log,folder.toFile(),config,db,redis);
        var faq = new FaqCore(folder.toFile());
        var bot = new DiscordBot(host,config,faq);
        host.setDiscordBot(bot);
        host.attachLinkService(new DiscordLinkService(host));
        try {
            // Vérifier ce que le bot peut répondre, indépendamment du nombre de fiches publiées.
            for (var check : java.util.Map.of(
                    "/link", "link",
                    "/collections", "collections",
                    "Les collections restent à la fin de saison ?", "collections",
                    "Combien de paliers pour les clés ?", "collections_cles",
                    "Où voir mon classement Discord ?", "stats_discord",
                    "/mondes warzone", "warzone").entrySet()) {
                var answer = faq.lookup(check.getKey(), null).answer();
                if (answer == null || !check.getValue().equals(answer.getId()))
                    throw new AssertionError("FAQ · " + check.getKey());
            }
            int forms=0;
            for (var section : BotControls.Section.values()) {
                var state = bot.controls().state();
                ModConfigPanelListener.form(section,state,"1234567890123456789").toData();
                state.edit(section,java.util.Map.of());
                forms++;
            }
            var registry=SlashCommandManager.class.getDeclaredMethod("commands");
            registry.setAccessible(true);
            var commands=(java.util.List<?>)registry.invoke(null);
            for (var cmd : commands) ((net.dv8tion.jda.api.interactions.commands.build.CommandData)cmd).toData();
            new SlashCommandManager(host,config,faq);
            new CountingListener(host,config);
            new GameToBotBridge(log,bot,host,redis);
            Class.forName("fr.cantale.discordbot.DiscordBotMain");
            if (args.length>1 && args[1].equals("sql")) {
                if (!"127.0.0.1".equals(System.getenv("CANTALE_DB_HOST"))
                        || !System.getenv("CANTALE_DB_NAME").matches("cantale_test[0-9]+"))
                    throw new AssertionError("Base de test isolée requise");
                if (!db.start()) throw new AssertionError("Connexion SQL");
                try (var sql=db.getConnection()) {
                    BotStore.initialize(sql);
                    DiscordDelivery.initialize(sql);
                    fr.cantale.plugin.database.DiscordPaymentRepository.initialize(sql);
                    bot.controls().refresh(sql);
                    SupportHistory.summary(sql, "smoke", 7, System.currentTimeMillis());
                    ChallengeBoard.read(sql, 1, System.currentTimeMillis());
                    fr.cantale.plugin.database.EventBets.list(sql, null, null);
                    if (fr.cantale.plugin.events.Quiz.BANK.isEmpty()) throw new AssertionError("Quiz");
                }
                new ModListener(host,config,event -> { throw new AssertionError(); });
                System.out.println("SQL autonome OK");
            } else if (args.length>1) {
                if (!"127.0.0.1".equals(System.getenv("CANTALE_REDIS_HOST"))) throw new AssertionError("Redis non isolé");
                boolean up=redis.start();
                if (up != args[1].equals("online")) throw new AssertionError("Redis");
                if (up) {
                    var key="recette:"+java.util.UUID.randomUUID();
                    redis.setex(key,15,"OK");
                    if (!"OK".equals(redis.get(key))) throw new AssertionError("Redis lecture");
                }
                System.out.println("Redis " + up);
            }
            System.out.printf("OK · %d commandes, %d formulaires, %d fiches%n", commands.size(),forms,faq.getEntries().size());
        } finally {
            bot.stop();
            host.shutdown();
            redis.close();
            db.close();
        }
    }
}
