package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.quests.GeneratedQuest;
import fr.cantale.plugin.quests.QuestEngine;
import fr.cantale.plugin.quests.QuestPeriod;
import fr.cantale.plugin.quests.QuestScope;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import fr.cantale.plugin.quests.QuestDisplay;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class QuestFactionUI extends BaseUI {

    private final QuestPeriod period;
    private List<GeneratedQuest> quests = List.of();

    public QuestFactionUI(CantalePlugin plugin, Player player, QuestPeriod period) {
        super(plugin, player, "§6Royaume (" + period.shortLabel() + ")", 6);
        this.period = period;
    }

    public QuestFactionUI(CantalePlugin plugin, Player player) {
        this(plugin, player, QuestPeriod.DAILY);
    }

    @Override
    protected void init() {
        inventory.clear();
        fillEmpty();
        QuestEngine engine = plugin.getQuestEngine();
        quests = engine.pool(QuestScope.FACTION, period);
        Faction fac = plugin.getFactionManager().getPlayerFaction(player.getUniqueId());
        var deadline = QuestDisplay.time(period, java.time.Instant.now(), engine.seasons().endsAt());
        var rewards = QuestDisplay.rewards(engine.config(), period);
        int slot = 0;
        for (GeneratedQuest q : quests) {
            if (slot >= 45) break;
            Integer winner = engine.winner(q.id());
            int ours = fac == null ? 0 : engine.progress("f:" + fac.getId(), q.id());
            int pct = q.amount() <= 0 ? 0 : Math.min(100, (int) (ours * 100L / q.amount()));
            List<Map.Entry<Integer, Integer>> rank = engine.factionRanking(q.id());
            String lead = "§7Personne";
            if (!rank.isEmpty()) {
                Faction leadFac = plugin.getFactionManager().getFaction(rank.get(0).getKey());
                String name = leadFac != null ? leadFac.getName() : ("#" + rank.get(0).getKey());
                int leadPct = q.amount() <= 0 ? 0 : Math.min(100, (int) (rank.get(0).getValue() * 100L / q.amount()));
                lead = "§e" + name + " §7(" + leadPct + "%)";
            }
            Faction winnerFac = winner == null ? null : plugin.getFactionManager().getFaction(winner);
            String winnerLine = winner == null
                    ? "§aCourse en cours"
                    : "§6Gagné par §e" + (winnerFac != null ? winnerFac.getName() : "#" + winner);
            Material icon = winner != null ? Material.GOLD_BLOCK : MenuIcons.objective(q);
            List<String> lore = new ArrayList<>();
            lore.add(winnerLine);
            lore.add(deadline);
            lore.add(fac == null ? "§eRejoins un royaume pour participer" :
                    "§7Ton royaume §f" + ours + " / " + q.amount() + " (" + pct + "%)");
            if (fac == null) lore.add("§7Objectif §f" + q.amount());
            lore.add("§7En tête · " + lead);
            lore.addAll(rewards);
            setItem(slot, icon, "§b" + q.title(), lore.toArray(String[]::new));
            slot++;
        }
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        if (slot == size - 9) plugin.getUIManager().goBack(player);
        else if (slot == size - 5) close();
        else if (slot == size - 1) open();
    }
}
