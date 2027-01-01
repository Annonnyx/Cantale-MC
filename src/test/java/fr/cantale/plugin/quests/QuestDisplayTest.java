package fr.cantale.plugin.quests;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestDisplayTest {
    @Test void parisBoundariesAndSummerTime() {
        var now = Instant.parse("2026-03-28T23:00:00Z");
        assertEquals(Instant.parse("2026-03-29T22:00:00Z"),QuestDisplay.deadline(QuestPeriod.DAILY,now,0));
        assertEquals(Instant.parse("2026-03-29T22:00:00Z"),QuestDisplay.deadline(QuestPeriod.WEEKLY,now,0));
        assertEquals(Instant.parse("2026-03-31T22:00:00Z"),QuestDisplay.deadline(QuestPeriod.MONTHLY,now,0));
        assertTrue(QuestDisplay.time(QuestPeriod.DAILY,now,0).contains("23 h"));
        assertTrue(QuestDisplay.time(QuestPeriod.SEASONAL,now,now.getEpochSecond()).contains("Renouvellement en cours"));
        assertTrue(QuestDisplay.time(QuestPeriod.SEASONAL,now,now.plusSeconds(5).getEpochSecond()).contains("< 1 min"));
    }

    @Test void cannotOfferAcceptanceWhenPeriodIsBusy() {
        assertTrue(QuestDisplay.soloAction(false,false,true).contains("active"));
        assertTrue(QuestDisplay.soloAction(false,false,false).contains("accepter"));
        assertTrue(QuestDisplay.soloAction(false,true,true).contains("gérer"));
        assertTrue(QuestDisplay.soloAction(true,false,true).contains("Terminée"));
    }

    @Test void rewardsReflectConfigurationAndPeriod() {
        QuestConfig config = new QuestConfig(null);
        var day = String.join(" ", QuestDisplay.rewards(config,QuestPeriod.DAILY));
        assertTrue(day.contains("50 points"));
        assertTrue(day.contains(config.participantCantox() + " Cantox"));
        assertTrue(day.contains(config.topKeys().getFirst().getItemName()));
        assertFalse(day.contains("générateur"));
        assertTrue(String.join(" ", QuestDisplay.rewards(config,QuestPeriod.WEEKLY)).contains("15 %"));
    }

    @Test void lastContributorGetsOnlyRemainingPoints() {
        var scores = new HashMap<UUID, Integer>();
        UUID member = UUID.randomUUID();
        assertEquals(1,QuestEngine.creditContribution(scores,member,1,7));
        assertEquals(1,scores.get(member));
        assertEquals(0,QuestEngine.creditContribution(scores,member,0,9));
        assertEquals(1,scores.get(member));
    }
}
