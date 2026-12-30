package fr.cantale.plugin.discord;

import java.net.URI;
import java.util.*;
import java.util.regex.Pattern;
import fr.cantale.plugin.discord.BotControls.State;

/** Décision locale sans I/O. Les données de conversation ne sont jamais journalisées ici. */
public final class ModerationFilter {
    private ModerationFilter() {}
    private static final Pattern INVITE = Pattern.compile("(?i)\\b(?:discord\\.gg|discord(?:app)?\\.com/invite)/[a-z0-9-]+");
    private static final Pattern URL = Pattern.compile("(?i)\\b(?:https?://|www\\.)[^\\s<>]+");
    private static final Pattern MENTION = Pattern.compile("<@[!&]?[0-9]+>|@(?:everyone|here)\\b");
    public enum Violation { WORD, INVITE, LINK, PING, CAPS, SPAM }

    static String allowedHost(String entry) {
        String text = entry.strip().toLowerCase(Locale.ROOT);
        try {
            URI uri = URI.create(text.contains("://") ? text : "https://" + text);
            if (uri.getHost()==null || uri.getRawUserInfo()!=null || !uri.getHost().contains(".")) return null;
            return uri.getHost();
        } catch (IllegalArgumentException invalid) { return null; }
    }

    public static Violation check(String text, State rule) {
        if (!rule.on("filters") || text.isBlank()) return null;
        String lower = text.toLowerCase(Locale.ROOT);
        if (rule.on("words")) for (String word : rule.list("blocked"))
            if (!word.isBlank() && lower.contains(word.strip().toLowerCase(Locale.ROOT))) return Violation.WORD;
        if (rule.on("invites") && INVITE.matcher(text).find()) return Violation.INVITE;
        if (rule.on("links")) {
            var links = URL.matcher(text);
            while (links.find()) {
                String host = allowedHost(links.group());
                if (host==null || rule.list("domains").stream().map(ModerationFilter::allowedHost)
                        .filter(Objects::nonNull).noneMatch(domain -> host.equals(domain) || host.endsWith("." + domain)))
                    return Violation.LINK;
            }
        }
        if (rule.on("ping") && MENTION.matcher(text).results().limit(rule.number("mentions")).count() >= rule.number("mentions"))
            return Violation.PING;
        if (rule.on("caps")) {
            int letters=0, caps=0;
            for (int i=0; i<text.length(); i++) {
                char c = text.charAt(i);
                if (Character.isLetter(c)) letters++;
                if (Character.isUpperCase(c)) caps++;
            }
            if (letters >= rule.number("letters") && caps*100 >= rule.number("percent")*letters) return Violation.CAPS;
        }
        return null;
    }

    public enum Action { DELETE, WARN, MUTE, KICK, BAN }
    public static Action action(State s, int count, Violation kind) {
        if (kind==Violation.PING) return s.on("pingMute") ? Action.MUTE : Action.DELETE;
        if (!s.on("scale")) return Action.WARN;
        if (s.on("autoBan") && count>=s.number("ban")) return Action.BAN;
        if (s.on("autoKick") && count>=s.number("kick")) return Action.KICK;
        if (count>=s.number("mute")) return Action.MUTE;
        return count>=s.number("warn") ? Action.WARN : Action.DELETE;
    }

    public static final class Spam {
        private record Seen(long time, UUID last, int copies, ArrayDeque<Long> times) {}
        private final LinkedHashMap<String, Seen> seen = new LinkedHashMap<>(128,0.75f,true);
        public synchronized boolean detect(String key, String text, long now, State s) {
            if (s.number("spam")==0 || text.isBlank()) return false;
            String value = text.strip().toLowerCase(Locale.ROOT);
            int run=1;
            for (int i=1;i<value.length();i++) {
                run = value.charAt(i)==value.charAt(i-1) ? run+1 : 1;
                if (run>=s.number("repeat") && !Character.isWhitespace(value.charAt(i))) return true;
            }
            long start = now-s.number("seconds")*1000L;
            Seen old=seen.get(key);
            var times=old==null ? new ArrayDeque<Long>() : old.times;
            while (!times.isEmpty() && times.getFirst()<=start) times.removeFirst();
            times.addLast(now);
            while (times.size()>100) times.removeFirst();
            UUID fingerprint = UUID.nameUUIDFromBytes(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            int copies=old!=null && old.time>start && old.last.equals(fingerprint) ? old.copies+1 : 1;
            seen.put(key,new Seen(now,fingerprint,copies,times));
            if (seen.size()>8192) seen.pollFirstEntry();
            return copies>=s.number("copies") || times.size()>=s.number("burst");
        }
        public synchronized void expire(long now) { seen.values().removeIf(x -> x.time<=now-120000); }
    }
}
