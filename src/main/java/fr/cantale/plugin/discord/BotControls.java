package fr.cantale.plugin.discord;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.sql.*;
import java.util.*;

/** Réglages par guilde. Une révision obsolète ne peut pas écraser une édition concurrente. */
public final class BotControls {
    public record Field(String key, String label, int min, int max) {
        String parse(String value) {
            String text = value.strip().toLowerCase(Locale.ROOT);
            if (max == 0) {
                if (text.length() > 3500) throw new IllegalArgumentException("Liste trop longue.");
                return String.join("\n", text.lines().flatMap(line -> Arrays.stream(line.split(",")))
                        .map(String::strip).filter(s -> !s.isBlank()).distinct().toList());
            }
            if (min == 0 && max == 1) text = switch (text) {
                case "oui", "on", "true" -> "1";
                case "non", "off", "false" -> "0";
                default -> text;
            };
            try {
                int n = Integer.parseInt(text);
                if (n >= min && n <= max) return Integer.toString(n);
            } catch (NumberFormatException ignored) {}
            throw new IllegalArgumentException(label + " · valeur attendue entre " + min + " et " + max + ".");
        }
    }

    private static Field flag(String key, String label) { return new Field(key, label + " (oui/non)", 0, 1); }
    private static Field number(String key, String label, int min, int max) { return new Field(key, label, min, max); }
    public enum Section {
        RAID("Protection anti-raid", flag("raid","Détection"), flag("lock","Bloquer les messages"),
                number("joins","Nombre d’arrivées",2,1000), number("window","Fenêtre en secondes",1,600),
                number("duration","Blocage en secondes",1,3600)),
        PING("Mentions", flag("ping","Filtre"), number("mentions","Dès ce nombre de mentions",1,100),
                flag("pingMute","Timeout immédiat"), number("pingTime","Timeout en secondes",1,2419200)),
        CAPS("Majuscules", flag("caps","Filtre"), number("percent","Pourcentage minimal",1,100),
                number("letters","Nombre minimal de lettres",2,1000)),
        LINKS("Liens et invitations", flag("links","Filtrer les liens"), flag("invites","Bloquer les invitations"),
                number("domains","Domaines autorisés, un par ligne",0,0)),
        WORDS("Mots interdits", flag("words","Filtre"), number("blocked","Mots ou expressions, un par ligne",0,0)),
        SPAM("Anti-spam", number("spam","0 arrêt · 1 observer · 2 filtrer",0,2),
                number("copies","Messages identiques de suite",2,50), number("seconds","Fenêtre en secondes",1,120),
                number("repeat","Répétitions d’un caractère",5,500), number("burst","Messages par fenêtre",3,100)),
        SCALE("Escalade sur 24 h", flag("scale","Escalade"), number("warn","Avertir à partir de",1,100),
                number("mute","Timeout à partir de",2,200), number("kick","Expulser à partir de",3,300),
                number("ban","Bannir à partir de",4,500)),
        ACTIONS("Sanctions", number("timeout","Timeout en secondes",1,2419200),
                flag("autoKick","Expulsion automatique"), flag("autoBan","Ban automatique"),
                number("purge","Historique effacé au ban, jours",0,7)),
        TRAP("Salon anti-bot", number("trap","0 arrêt · 1 supprimer · 2 bannir",0,2),
                number("trapDays","Historique effacé au ban, jours",0,7)),
        LOGS("Journal privé", flag("logs","Journal Discord"), flag("edits","Modifications et suppressions"),
                flag("roles","Changements de rôle"), number("cache","Messages en cache",1,10000)),
        MODULES("Services Discord", flag("filters","Modération automatique"),flag("chat","Pont du chat"),
                flag("faq","FAQ automatique Discord"),flag("notices","File des annonces"),flag("count","Compteur")),
        BUMP("Rappel de bump", flag("bump","Rappel"),flag("here","Mention @here"));

        public final String title;
        public final List<Field> fields;
        Section(String title, Field... fields) { this.title=title; this.fields=List.of(fields); }
    }

    public record State(String version, Map<String,String> values) {
        public State { values = Map.copyOf(values); }
        public int number(String key) { return Integer.parseInt(values.get(key)); }
        public boolean on(String key) { return number(key)==1; }
        public List<String> list(String key) { return values.get(key).lines().toList(); }
        public String display(Field f) {
            return f.min==0 && f.max==1 ? (on(f.key) ? "oui" : "non") : values.get(f.key);
        }
        public State edit(Section section, Map<String,String> changes) {
            var next = new HashMap<>(values);
            for (var field : section.fields) {
                if (changes.containsKey(field.key)) next.put(field.key,field.parse(changes.get(field.key)));
            }
            State state = new State(UUID.randomUUID().toString(),next);
            if (!(state.number("warn") < state.number("mute") && state.number("mute") < state.number("kick")
                    && state.number("kick") < state.number("ban")))
                throw new IllegalArgumentException("Les seuils doivent augmenter de l’avertissement au ban.");
            if (section==Section.LINKS) for (String domain : state.list("domains"))
                if (ModerationFilter.allowedHost(domain)==null) throw new IllegalArgumentException("Domaine invalide. Exemple · cantale.world");
            return state;
        }
    }

    private final String key;
    private final State initial;
    private volatile State current;
    private static final Gson JSON = new Gson();

    public BotControls(long guild, Map<String,String> defaults) {
        key = "controls/" + guild;
        initial = current = new State("initial",defaults);
    }
    public State state() { return current; }
    public static BotControls from(DiscordConfig cfg) {
        Map<String,String> v = new HashMap<>();
        for (var section : Section.values()) for(var f : section.fields)
            v.put(f.key, f.min==0 && f.max==1 ? "1" : Integer.toString(f.min));
        v.put("raid", bit(cfg.isAntiRaid())); v.put("lock",bit(cfg.isRaidLockdown()));
        v.put("joins", ""+cfg.getRaidJoinThreshold()); v.put("window",""+cfg.getRaidJoinWindowSeconds());
        v.put("duration",""+cfg.getRaidLockdownDurationSeconds());
        v.put("ping",bit(cfg.isAntiPing())); v.put("mentions",""+cfg.getMaxMentions());
        v.put("pingMute",bit(cfg.isMuteOnPing())); v.put("pingTime",""+cfg.getMuteOnPingDurationSeconds());
        v.put("caps",bit(cfg.isAntiCaps())); v.put("percent",""+cfg.getCapsPercent()); v.put("letters","8");
        v.put("links",bit(cfg.isAntiLinks())); v.put("invites",bit(cfg.isAntiInvites()));
        v.put("domains",String.join("\n",cfg.getAllowedLinks())); v.put("blocked",String.join("\n",cfg.getBannedWords()));
        v.put("scale",bit(cfg.isEscalationEnabled()));
        int warn = Math.clamp(cfg.getWarnThreshold(),1,100);
        int mute = Math.clamp(cfg.getMuteThreshold(),warn+1,200);
        int kick = Math.clamp(cfg.getKickThreshold(),mute+1,300);
        v.put("warn",""+warn); v.put("mute",""+mute); v.put("kick",""+kick); v.put("ban",""+(kick+2));
        v.put("timeout","3600"); v.put("purge","7"); v.put("trap","2"); v.put("trapDays","7");
        v.put("cache",""+cfg.getMessageCacheSize());
        v.put("spam","1"); v.put("copies","3"); v.put("seconds","10"); v.put("repeat","15"); v.put("burst","8");
        for (var section : Section.values()) for(var f : section.fields) if (f.max>0)
            v.put(f.key,""+Math.clamp(Integer.parseInt(v.get(f.key)), f.min, f.max));
        return new BotControls(cfg.getGuildId(),v);
    }
    private static String bit(boolean b) { return b ? "1" : "0"; }

    public synchronized State refresh(Connection db) throws SQLException {
        try (var s = db.prepareStatement("SELECT holder,payload FROM bot_state WHERE state_key=?")) {
            s.setString(1,key);
            try (var rows = s.executeQuery()) {
                if (!rows.next()) return current=initial;
                if (current.version.equals(rows.getString(1))) return current;
                Map<String,String> values = JSON.fromJson(rows.getString(2), new TypeToken<Map<String,String>>() {});
                var merged = new HashMap<>(initial.values);
                merged.putAll(values);
                return current = new State(rows.getString(1),merged);
            }
        }
    }

    public synchronized boolean save(Connection db, State before, State after) throws SQLException {
        String data = JSON.toJson(after.values);
        int changed;
        if ("initial".equals(before.version)) {
            try {
                changed = BotStore.update(db,"INSERT INTO bot_state(state_key,payload,holder,lease_until,changed_ms) VALUES(?,?,?,0,?)",
                        key,data,after.version,System.currentTimeMillis());
            } catch (SQLException e) { if (!BotStore.duplicate(e)) throw e; changed=0; }
        } else {
            changed = BotStore.update(db,"UPDATE bot_state SET payload=?,holder=?,changed_ms=? WHERE state_key=? AND holder=?",
                    data,after.version,System.currentTimeMillis(),key,before.version);
        }
        if (changed!=1) { refresh(db); return false; }
        current=after;
        return true;
    }
}
