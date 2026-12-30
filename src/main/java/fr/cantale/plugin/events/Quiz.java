package fr.cantale.plugin.events;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Catalogue commun à ChatReaction et au bot autonome, sans dépendance Paper. */
public record Quiz(String question, String answer, String other, String last) {
    public static final List<Quiz> BANK = List.of(
            new Quiz("Quelle monnaie sert aux échanges entre joueurs sur Cantale ?", "Cantox", "Couronnes", "Émeraudes"),
            new Quiz("Quelle commande liste les événements ? (sans /)", "events", "agenda", "planning"),
            new Quiz("Quelle poudre complète les quatre lingots de fer pour fabriquer une boussole ?", "redstone", "charbon", "lapis"),
            new Quiz("Combien de planches faut-il pour fabriquer un coffre simple ?", "8", "6", "9"),
            new Quiz("Combien de blocs mesure le côté horizontal d’un chunk ?", "16", "32", "64"),
            new Quiz("Dans quelle dimension trouve-t-on les forteresses des Blazes ?", "Nether", "End", "Overworld"),
            new Quiz("Quel animal mange du bambou et éternue quand il est petit ?", "panda", "lama", "loup"),
            new Quiz("Quel bloc sert à réparer et renommer des outils avec des niveaux ?", "enclume", "établi", "four"),
            new Quiz("Quel effet négatif inflige une araignée venimeuse ?", "poison", "nausée", "faim"),
            new Quiz("Combien de diamants faut-il pour fabriquer une pioche en diamant ?", "3", "2", "5"),
            new Quiz("Quel métal permet de fabriquer un seau ?", "fer", "or", "cuivre"),
            new Quiz("Combien de laines de même couleur faut-il pour fabriquer un lit ?", "3", "2", "4"),
            new Quiz("Quelle gemme verte sert de monnaie aux villageois ?", "émeraude", "améthyste", "diamant"),
            new Quiz("Quelle commande affiche les warps de royaume ? (sans /)", "rw", "fw", "warp"),
            new Quiz("Quel animal apprivoise-t-on avec des os ?", "loup", "renard", "chat"),
            new Quiz("Quel bloc forme le cadre d’un portail du Nether ?", "obsidienne", "basalte", "quartz")
    );

    public static int randomIndex() { return ThreadLocalRandom.current().nextInt(BANK.size()); }

    public boolean accepts(String message) {
        return message != null && message.length() <= 64 && normalize(answer).equals(normalize(message));
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }

    public List<String> choices() { return List.of(answer, other, last); }
}
