package fr.cantale.plugin.chatbot.faq;

import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class FaqReleaseTest {
    @Test void lot9() throws Exception {
        Path dir=Path.of("src/test/resources/bots");
        Set<String> unique = new HashSet<>();
        for (String row:Files.readAllLines(dir.resolve("reference.tsv"))) unique.add(row.split("\t")[2]);
        for (String row:Files.readAllLines(dir.resolve("validation.txt"))) {
            var fields=row.split("[|]");
            unique.add(fields[1]); unique.add(fields[2]);
        }
        var repo=new FaqRepository(Path.of("src/main/resources/faq.yml").toFile());
        var settings=repo.loadAndGetConfig();
        var core=new FaqCore(repo);
        var reverse=new FaqMatcher(repo.getEntries().reversed());
        for (String channel : new String[]{null,settings.getDiscordChannels().getFirst().toString()}) {
            List<Long> chat=new ArrayList<>(), direct=new ArrayList<>();
            int correct=0, lookup=0, intrusions=0, arbitrary=0;
            for (String row:Files.readAllLines(dir.resolve("lot9.txt"))) {
                String[] fields=row.split("[|]");
                for (String q : List.of(fields[1],fields[2])) {
                    if (channel==null) assertTrue(unique.add(q),q);
                    long t=System.nanoTime();
                    var reply=core.automatic(q,"sample",channel);
                    chat.add(System.nanoTime()-t);
                    if (reply!=null) {
                        assertEquals(channel!=null,reply.broadcast());
                        core.finish(reply,false);
                    }
                    t=System.nanoTime();
                    var decision=core.lookup(q,channel);
                    direct.add(System.nanoTime()-t);
                    assertEquals(decision,reverse.rank(FaqNormalizer.normalize(q),settings.getConfidenceThreshold(),channel),q);
                    switch (fields[0]) {
                        case "silence" -> { if (reply!=null) intrusions++; }
                        case "choix" -> { if (reply!=null || decision.answer()!=null) arbitrary++; }
                        default -> {
                            if (reply!=null) { assertEquals(fields[0],reply.entry().getId(),q); correct++; }
                            if (decision.answer()!=null) { assertEquals(fields[0],decision.answer().getId(),q); lookup++; }
                        }
                    }
                }
            }
            Collections.sort(chat); Collections.sort(direct);
            System.out.printf("Lot 9 %s · chat %d, recherche %d, intrusions %d, arbitraires %d · p95 µs %d / %d%n",
                    channel==null?"Minecraft":"Discord", correct,lookup,intrusions,arbitrary,chat.get(189)/1000,direct.get(189)/1000);
            assertEquals(470,unique.size());
            assertEquals(0,intrusions+arbitrary);
            assertTrue(correct>=90 && lookup>=90);
        }
    }
}
