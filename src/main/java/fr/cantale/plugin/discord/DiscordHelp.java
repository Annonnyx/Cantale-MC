package fr.cantale.plugin.discord;

/**
 * Textes joueur de {@code /help} et {@code /aide} Discord.
 * Vocabulaire Royaume S1 : pas de vies, pas de PASDIC nommé, pas de deathban.
 */
public final class DiscordHelp {

    private DiscordHelp() {
    }

    public static String title() {
        return "Cantale — Aide Saison 1";
    }

    public static String playerBody() {
        return """
                **Serveur** `play.cantale.world` · Java et Bedrock · respawn libre.

                **En jeu — commandes utiles**
                `/r` — royaume (création, claims, banque, guerre)
                `/rc` — chat de royaume
                `/rw` — warps de royaume publics
                `/mondes` — Hub, Build, Ressources, Warzone
                `/guide` — tutoriel Saison 1
                `/faq` — questions fréquentes
                `/prestige` — prestige joueur et prestige de royaume
                `/sell` — vendre au shop Cantox
                `/boutique` — boutique Couronnes (jamais de Cantox)
                `/rshop` — coffres-shops de royaume
                `/link` — lier Minecraft et Discord (Java et Bedrock)

                **Discord — commandes joueur**
                `/faq question` — réponse privée avec suggestions
                `/help` ou `/aide` — cette aide
                `/quiz` — entraînement · `/defis` — top 5 des royaumes · `/paris` — résultats
                `/stats` `/status` — état du serveur Minecraft
                `/profile <pseudo>` — profil Minecraft
                `/balance` `/bal` — solde Cantox (compte lié)
                `/leaderboard` `/classement` — classements joueurs
                `/fleaderboard` `/fclassement` — classements de royaume (PvP, Build, Économie, Events)
                `/link` `/unlink` — lier ou délier le compte
                `/pay` — payer un joueur en Cantox
                `/daily` `/journalier` — récompense quotidienne
                `/msg` — message privé vers un joueur en jeu
                `/ticket close` ou bouton **Fermer le ticket** — fermer son ticket

                Les claims renforcés protègent le territoire. Le site : https://www.cantale.world
                """;
    }

    public static String staffBody() {
        return """
                **Staff Discord**
                `/warn` — avertissement Discord uniquement (pas de `/warn` en jeu)
                `/mute` `/kick` `/ban` `/clear` `/infractions` `/modstats [jours]`
                `/giveaway` `/annonce` `/miseajour` `/tournoi` `/event` `/partenariat`
                `/ticket setup` `/ticket prendre` `/ticket attente` `/ticket suivi`
                `/modconfig` `/rappel-bump` `/bot-etat` (admin) `/rules setup` `/faq-admin`
                `/linkforce` `/forceunlink`
                `/say` `/off` — propriétaire
                """;
    }

    public static boolean mentionsForbiddenIdentity(String text) {
        if (text == null) {
            return false;
        }
        String lower = text.toLowerCase();
        return lower.contains("pasdic")
                || lower.contains("deathban")
                || lower.contains("trois vies")
                || lower.contains("hardcore")
                || lower.contains("/givevie")
                || lower.contains("la liste");
    }
}
