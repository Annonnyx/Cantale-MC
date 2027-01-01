package fr.cantale.plugin.quests;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class QuestRotationTest {
    @Test void drawIsStableAndStartsWithFourDistinctActivities() {
        var templates = new ArrayList<QuestTemplate>();
        for (var type : QuestObjectiveType.values()) {
            for (int i = 0; i < 10; i++) templates.add(new QuestTemplate(type.name() + i, "Test", type, "X", 10));
        }
        var draw = QuestRotation.shuffle(templates, new Random(20));
        assertEquals(templates.size(), draw.stream().distinct().count());
        assertEquals(draw, QuestRotation.shuffle(templates, new Random(20)));
        assertNotEquals(draw, QuestRotation.shuffle(templates, new Random(21)));
        var first = draw.subList(0, 4).stream().map(QuestTemplate::objective).toList();
        assertEquals(4, first.stream().distinct().count());
        assertFalse(first.contains(QuestObjectiveType.KILL_PLAYER));
        assertFalse(first.contains(QuestObjectiveType.DISTANCE));
    }

    @Test void oldDrawSurvivesEvenWhenOldIdsWouldHaveTakenEveryRareSlot() {
        var candidates = new ArrayList<GeneratedQuest>();
        for (int i = 0; i < 8; i++) candidates.add(new GeneratedQuest("id" + i, "template" + i, "Test",
                QuestObjectiveType.MINE, "COAL", 9, QuestPeriod.DAILY, QuestScope.SOLO, 50, 0));
        var active = new ArrayList<>(List.of(candidates.get(0), candidates.get(4)));
        QuestRotation.expand(active, candidates, 8);
        assertEquals(8, active.stream().map(GeneratedQuest::id).distinct().count());
        assertSame(candidates.get(0), active.getFirst());
        assertSame(candidates.get(4), active.get(1));
        assertEquals(2, active.stream().filter(GeneratedQuest::rare).count());
        var rare = active.stream().filter(GeneratedQuest::rare).findFirst().orElseThrow();
        assertEquals(12, rare.amount());
        assertEquals(800, rare.bonusCantox());
        assertSame(rare, QuestRotation.asRare(rare));
        assertEquals(rare, GeneratedQuest.deserialize(rare.serialize()));
        QuestRotation.expand(active, candidates, 8);
        assertEquals(8, active.size());
    }

    @Test void kingdomDoesNotConsumePersonalRareQuests() {
        var q = new GeneratedQuest("1", "x", "Test", QuestObjectiveType.SMELT, "GLASS", 200,
                QuestPeriod.SEASONAL, QuestScope.FACTION, 0, 0);
        assertSame(q, QuestRotation.asRare(q));
        var active = new ArrayList<GeneratedQuest>();
        QuestRotation.expand(active, List.of(q), 1);
        assertEquals(List.of(q), active);
    }
}
