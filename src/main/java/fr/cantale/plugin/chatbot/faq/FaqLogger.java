package fr.cantale.plugin.chatbot.faq;

import java.util.concurrent.atomic.LongAdder;

/** Compteurs en mémoire uniquement. Aucun texte, identifiant ou code de liaison. */
public final class FaqLogger {
    private final LongAdder minecraft = new LongAdder();
    private final LongAdder discord = new LongAdder();

    public void logUnmatched(String source) {
        if ("discord".equals(source)) discord.increment();
        else minecraft.increment();
    }

    public long unmatched(String source) {
        return ("discord".equals(source) ? discord : minecraft).sum();
    }
}
