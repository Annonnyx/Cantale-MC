package fr.cantale.plugin.quests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

final class QuestRotation {
    private QuestRotation() {}

    /** Conserver les instances existantes telles quelles, y compris les quêtes déjà acceptées. */
    static void expand(List<GeneratedQuest> current, List<GeneratedQuest> candidates, int target) {
        var ids = new HashSet<String>();
        current.forEach(q -> ids.add(q.id()));
        int rareNeeded = (target + 3) / 4 - (int) current.stream().filter(GeneratedQuest::rare).count();
        for (var candidate : candidates) {
            if (current.size() >= target) break;
            if (!ids.add(candidate.id())) continue;
            boolean rare = candidate.scope() == QuestScope.SOLO && rareNeeded > 0;
            if (rare) rareNeeded--;
            current.add(rare ? asRare(candidate) : candidate);
        }
    }

    static GeneratedQuest asRare(GeneratedQuest q) {
        if (q.rare() || q.scope() != QuestScope.SOLO) return q;
        return new GeneratedQuest(q.id(), q.templateId(), q.title(), q.objective(), q.targetKey(),
                (int) Math.ceil(q.amount() * 1.25), q.period(), q.scope(), q.bonusCantox() + 750, q.bonusLives(), true);
    }

    // Répartir les quatre grands métiers dans le tirage sans imposer du PvP à chaque période.
    static List<QuestTemplate> shuffle(List<QuestTemplate> templates, Random rng) {
        var groups = new EnumMap<QuestObjectiveType, List<QuestTemplate>>(QuestObjectiveType.class);
        var extras = new ArrayList<QuestTemplate>();
        for (var t : templates) {
            if (t.objective() == QuestObjectiveType.DISTANCE || t.objective() == QuestObjectiveType.KILL_PLAYER)
                extras.add(t);
            else groups.computeIfAbsent(t.objective(), ignored -> new ArrayList<>()).add(t);
        }
        var result = new ArrayList<QuestTemplate>(templates.size());
        for (var group : groups.values()) {
            Collections.shuffle(group, rng);
            result.add(group.removeLast());
            extras.addAll(group);
        }
        Collections.shuffle(result, rng);
        Collections.shuffle(extras, rng);
        result.addAll(extras);
        return result;
    }
}
