package fr.cantale.plugin.discord;

import fr.cantale.plugin.database.SqlTransaction;
import fr.cantale.plugin.discord.host.DiscordHost;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/** Le dépôt public est lu sans checkout, sans clé et sans exécution des fichiers du projet. */
public final class GitChangelog implements Runnable {
    static final long CHANNEL = 1504900497964929155L;
    static final String PROJECT = "https://github.com/Annonnyx/Cantale-MC";
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{40}");
    private final DiscordHost host;
    private final AtomicBoolean running = new AtomicBoolean();

    GitChangelog(DiscordHost host) { this.host = host; }

    @Override public void run() {
        var bot = host.getDiscordBot();
        if (!bot.isConnected() || !running.compareAndSet(false,true)) return;
        Thread.startVirtualThread(() -> {
            try {
                long guild = bot.getConfig().getGuildId();
                var channel = bot.getJda().getTextChannelById(CHANNEL);
                if (channel == null || channel.getGuild().getIdLong() != guild || !channel.canTalk()) return;
                String key = "github:Annonnyx/Cantale-MC:" + guild;
                String before;
                try (var db = host.getDatabaseManager().getConnection()) { before = BotStore.read(db,key); }
                var repo = host.getDataFolder().toPath().resolve("changelog.git");
                Batch batch = poll(repo, PROJECT + ".git", before);
                if (batch == null) return;
                try (var db = host.getDatabaseManager().getConnection()) {
                    int count = store(db, guild, key, before, batch);
                    host.getLogger().info("[Changelog] " + (before == null ? "Point de départ enregistré" :
                            count + " annonce(s) en file") + " · " + batch.heads.lines().count() + " branche(s)");
                }
            } catch (Exception e) {
                host.getLogger().warning("[Changelog] Lecture ou enregistrement impossible · " + e.getClass().getSimpleName());
            } finally { running.set(false); }
        });
    }

    record Change(String sha, String title, String body) {}
    record Batch(String heads, List<Change> changes) {}

    static int store(Connection db, long guild, String key, String before, Batch batch) throws SQLException {
        return SqlTransaction.execute(db, () -> {
            if (before == null) {
                BotStore.update(db, "INSERT INTO bot_state(state_key,payload,holder,lease_until,changed_ms) VALUES(?,?,'',0,?)",
                        key,batch.heads,System.currentTimeMillis());
                return 0;
            }
            if (BotStore.update(db,"UPDATE bot_state SET payload=?,changed_ms=? WHERE state_key=? AND payload=?",
                    batch.heads,System.currentTimeMillis(),key,before) != 1) return 0;
            int sent = 0;
            long time = System.currentTimeMillis();
            for (Change c : batch.changes) {
                if (DiscordOutbox.enqueueCommit(db, guild, CHANNEL, c.sha, c.title, c.body, time++)) sent++;
            }
            return sent;
        });
    }

    static Batch poll(Path repo, String origin, String before) throws Exception {
        var tips = new TreeMap<String,String>();
        for (String line : git(repo.getParent(), "ls-remote", "--heads", origin).lines().toList()) {
            String[] ref = line.split("\t", 2);
            if (ref.length != 2 || !SHA.matcher(ref[0]).matches() || !ref[1].startsWith("refs/heads/"))
                throw new IOException("Référence invalide");
            tips.put(ref[1].substring(11), ref[0]);
        }
        if (tips.isEmpty()) throw new IOException("Aucune branche");
        StringBuilder text = new StringBuilder();
        tips.forEach((name,sha) -> text.append(sha).append(' ').append(name).append('\n'));
        String heads = text.toString();
        if (heads.equals(before) && Files.exists(repo.resolve("HEAD"))) return null;
        Files.createDirectories(repo);
        if (!Files.exists(repo.resolve("HEAD"))) git(repo,"init","--bare","--quiet");
        git(repo,"fetch","--quiet","--no-tags","--no-auto-maintenance","--filter=blob:none",origin,
                "+refs/heads/*:refs/remotes/cantale/*");
        if (before == null) return new Batch(heads,List.of());
        Set<String> prior = new LinkedHashSet<>();
        for (String line : before.lines().toList()) {
            String sha = line.split(" ",2)[0];
            if (!SHA.matcher(sha).matches()) throw new IOException("Curseur invalide");
            prior.add(sha);
        }
        var changes = new LinkedHashMap<String,Change>();
        for (var tip : tips.entrySet()) {
            if (prior.contains(tip.getValue())) continue;
            List<String> args = new ArrayList<>(List.of("rev-list","--reverse","--topo-order",tip.getValue(),"--not"));
            args.addAll(prior);
            for (String sha : git(repo,args.toArray(String[]::new)).lines().toList()) {
                if (changes.containsKey(sha)) continue;
                String message = git(repo,"show","-s","--format=%s%n%b",sha);
                String files = git(repo,"diff-tree","--root","--first-parent","-m","-r","--no-renames",
                        "--no-commit-id","--name-only",sha);
                changes.put(sha, format(sha,tip.getKey(),message,files));
            }
        }
        return new Batch(heads,List.copyOf(changes.values()));
    }

    static Change format(String sha,String branch,String message,String files) {
        if (!SHA.matcher(sha).matches()) throw new IllegalArgumentException();
        String[] parts = message.strip().split("\\R",2);
        String title = parts[0].isBlank() ? "Mise à jour de Cantale" : safe(parts[0],220);
        String detail = parts.length < 2 ? "" : safe(parts[1].strip(),1700);
        List<String> paths = files.lines().filter(line -> !line.isBlank()).distinct().toList();
        StringBuilder body = new StringBuilder("Branche **").append(safe(branch,160)).append("** · [")
                .append(sha,0,8).append("](").append(PROJECT).append("/commit/").append(sha).append(")");
        if (!detail.isBlank()) body.append("\n\n").append(detail);
        if (!paths.isEmpty()) {
            body.append("\n\n").append(paths.size()).append(paths.size()==1 ? " fichier modifié" : " fichiers modifiés");
            paths.stream().limit(5).forEach(path -> body.append("\n• ").append(safe(path,145)));
            if (paths.size()>5) body.append("\n… et ").append(paths.size()-5).append(" autres");
        } else if (detail.isBlank()) body.append("\nAucun changement de fichier.");
        return new Change(sha,title,body.toString());
    }

    private static String safe(String value,int max) {
        String clean = value.replaceAll("[\\p{Cc}&&[^\\n]]|\\p{Cf}", " ").replace('@','＠')
                .replace('<','‹').replace('>','›').replace('`','’').replace('[','(').replace(']',')')
                .replace("*","∗").replace("||","¦¦").replace("://", "∶//");
        if (clean.length() <= max) return clean;
        int end = max - 1;
        if (Character.isHighSurrogate(clean.charAt(end-1))) end--;
        return clean.substring(0,end) + "…";
    }

    private static String git(Path dir,String... arguments) throws Exception {
        List<String> cmd = new ArrayList<>(List.of("git","-c","core.hooksPath=/dev/null","-c","credential.helper=",
                "-c","core.quotePath=false","-c","gc.auto=0"));
        cmd.addAll(List.of(arguments));
        var builder = new ProcessBuilder(cmd).directory(dir.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.environment().put("GIT_TERMINAL_PROMPT","0");
        var process = builder.start();
        try (var input = process.getInputStream()) {
            var result = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                try { return input.readNBytes(8_388_609); }
                catch (IOException e) { throw new UncheckedIOException(e); }
            }, task -> Thread.startVirtualThread(task));
            if (!process.waitFor(45, TimeUnit.SECONDS) || process.exitValue()!=0)
                throw new IOException("Git indisponible");
            byte[] bytes = result.get(5,TimeUnit.SECONDS);
            if (bytes.length > 8_388_608) throw new IOException("Réponse trop longue");
            return new String(bytes,StandardCharsets.UTF_8);
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }
}
