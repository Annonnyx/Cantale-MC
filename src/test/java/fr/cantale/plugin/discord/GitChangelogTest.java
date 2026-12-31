package fr.cantale.plugin.discord;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.sql.DriverManager;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class GitChangelogTest {
    @Test void announcementFitsAndDisablesInjectedMentions() {
        var c = GitChangelog.format("a".repeat(40),"feature/[test]","Titre @everyone\n<@123> " + "x".repeat(5000),
                "A\nB\nC\nD\nE\nF\nG");
        assertFalse((c.body() + c.title()).contains("@"));
        assertTrue(c.body().contains("7 fichiers modifiés"));
        assertTrue(c.body().contains("… et 2 autres"));
        assertTrue(c.body().length()<4096);
        assertTrue(c.body().contains("github.com/Annonnyx/Cantale-MC/commit/"));
    }

    @Test void noBackfillAndOneNoticePerCommitEvenAfterMerge(@TempDir Path temp) throws Exception {
        Path source = Files.createDirectory(temp.resolve("source"));
        Path mirror = temp.resolve("mirror");
        git(source,"init","-b","main");
        git(source,"commit","--allow-empty","-m","Historique");
        var initial = GitChangelog.poll(mirror,source.toString(),null);
        assertTrue(initial.changes().isEmpty());
        assertNull(GitChangelog.poll(mirror,source.toString(),initial.heads()));
        git(source,"switch","-c","feature/duels");
        Files.writeString(source.resolve("test.txt"), "a");
        git(source,"add","test.txt");
        git(source,"commit","-m","Ajout des équipes","-m","Les alliés sont protégés.");
        Files.writeString(source.resolve("test.txt"), "b");
        git(source,"commit","-am","Deuxième commit");
        var batch = GitChangelog.poll(mirror,source.toString(),initial.heads());
        assertEquals(2,batch.changes().size());
        assertTrue(batch.changes().getFirst().body().contains("feature/duels"));
        assertTrue(batch.changes().getFirst().body().contains("Les alliés sont protégés."));
        assertTrue(batch.changes().getLast().body().contains("test.txt"));
        git(source,"branch","-f","main","HEAD");
        var merged = GitChangelog.poll(mirror,source.toString(),batch.heads());
        assertTrue(merged.changes().isEmpty());
        try (var db = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            BotStore.initialize(db);
            assertEquals(0,GitChangelog.store(db,1,"git",null,initial));
            assertEquals(2,GitChangelog.store(db,1,"git",initial.heads(),batch));
            assertEquals(0,GitChangelog.store(db,1,"git",initial.heads(),batch));
            assertEquals(0,GitChangelog.store(db,1,"git",batch.heads(),merged));
            assertEquals(0,GitChangelog.store(db,1,"git",merged.heads(),batch));
            var notices = DiscordOutbox.reserve(db,1,System.currentTimeMillis()+1000);
            assertEquals(2,notices.size());
            assertEquals(GitChangelog.CHANNEL,notices.getFirst().channel());
        }
    }

    private static void git(Path dir,String... args) throws Exception {
        var command = new ArrayList<>(List.of("git","-c","user.name=Recette","-c","user.email=test@example.invalid",
                "-c","core.hooksPath=/dev/null","-c","commit.gpgsign=false"));
        command.addAll(List.of(args));
        var process = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true).start();
        String log = new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(0,process.waitFor(),log);
    }
}
