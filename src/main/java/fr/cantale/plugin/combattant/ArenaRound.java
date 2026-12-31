package fr.cantale.plugin.combattant;

import java.util.*;

/** Une manche appartient à une seule fosse. Une équipe vide représente un joueur solo. */
final class ArenaRound {
    enum Phase { PREPARATION, DECOMPTE, COMBAT, PAUSE }
    final Map<UUID,String> members = new LinkedHashMap<>();
    String id = UUID.randomUUID().toString();
    private Phase phase = Phase.PREPARATION;
    private boolean started;
    private boolean friendlyFire;
    private int remaining;
    private int generation;

    Phase phase() { return phase; }
    boolean live() { return phase == Phase.COMBAT; }
    boolean frozen() { return phase == Phase.DECOMPTE || phase == Phase.PAUSE; }
    boolean open() { return !started && phase == Phase.PREPARATION; }
    boolean friendlyFire() { return friendlyFire; }

    void register(UUID id,String team) {
        if (!open()) throw new IllegalStateException("Effectif verrouillé. Termine ou annule la manche.");
        members.put(id,team);
    }

    void friendlyFire(boolean value) {
        if (!open()) throw new IllegalStateException("Règle verrouillée pendant la manche.");
        friendlyFire = value;
    }

    private String side(UUID id) {
        String team = members.get(id);
        return team.isEmpty() ? "solo:"+id : "team:"+team;
    }

    boolean canHit(UUID from,UUID to,boolean bothInside) {
        return bothInside && live() && !from.equals(to) && members.containsKey(from) && members.containsKey(to)
                && (friendlyFire || !side(from).equals(side(to)));
    }

    boolean decided() {
        if (members.size() < 2) return true;
        return members.keySet().stream().map(this::side).distinct().limit(2).count() < 2;
    }

    boolean finished() { return started && decided(); }

    int start(int seconds) {
        if (seconds < 0 || seconds > 60) throw new IllegalArgumentException("Décompte de 0 à 60 secondes.");
        if (live() || phase == Phase.DECOMPTE) throw new IllegalStateException("Manche déjà lancée.");
        if (decided()) throw new IllegalStateException("Il faut au moins deux adversaires.");
        id = UUID.randomUUID().toString();
        remaining = seconds;
        phase = seconds == 0 ? Phase.COMBAT : Phase.DECOMPTE;
        started = true;
        return ++generation;
    }

    int tick(int token) {
        if (token != generation || phase != Phase.DECOMPTE) return -1;
        if (--remaining == 0) phase = Phase.COMBAT;
        return remaining;
    }

    void pause() {
        if (phase == Phase.PAUSE && !started) phase = Phase.PREPARATION;
        else phase = Phase.PAUSE;
        generation++;
    }
}
