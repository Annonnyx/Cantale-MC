package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.quests.GeneratedQuest;
import fr.cantale.plugin.quests.QuestPeriod;
import fr.cantale.plugin.quests.QuestDisplay;
import fr.cantale.plugin.quests.QuestEngine;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

public class QuestSoloUI extends BaseUI {
    private final QuestPeriod period;
    private List<GeneratedQuest> quests = List.of();
    private String confirmation;
    private String feedback;
    private String deniedId;

    public QuestSoloUI(CantalePlugin plugin, Player player, QuestPeriod period) {
        super(plugin, player, "§6Solo · " + period.french(), 6);
        this.period = period;
    }

    @Override
    protected void init() {
        inventory.clear();
        fillEmpty();
        var engine = plugin.getQuestEngine();
        var uuid = player.getUniqueId();
        quests = engine.available(uuid, period);
        String activeId = engine.acceptedId(uuid, period);
        String time = QuestDisplay.time(period, java.time.Instant.now(), engine.seasons().endsAt());
        var current = activeId == null ? null : engine.byId(activeId);
        boolean busy = current != null && quests.contains(current) && !engine.isCompleted(uuid.toString(), activeId);
        for (int i = 0; i < Math.min(45, quests.size()); i++) {
            var q = quests.get(i);
            boolean done = engine.isCompleted(uuid.toString(), q.id());
            boolean active = !done && q.id().equals(activeId);
            String action = QuestDisplay.soloAction(done, active, busy);
            boolean denied = busy && !active && !done && q.id().equals(deniedId);
            Material icon = done ? Material.LIME_DYE : active ? Material.WRITABLE_BOOK
                    : denied ? Material.BARRIER : MenuIcons.objective(q);
            setItem(i, icon, (q.rare() ? "§bRare · " : "§f") + q.title(),
                    action, time,
                    "§7Progression §f" + engine.progress(uuid.toString(), q.id()) + " / " + q.amount(),
                    "§7Récompense · clef " + switch (period) {
                        case DAILY -> "rare";
                        case WEEKLY, MONTHLY -> "épique";
                        case SEASONAL -> "mythique";
                    } + " et " + fr.cantale.plugin.prestige.PrestigeRules.QUEST_PLAYER_POINTS + " pts de prestige",
                    q.bonusCantox() > 0 ? "§6+" + q.bonusCantox() + " Cantox" : "§7" + period.french(),
                    busy && !active && !done ? "§eEn cours · " + current.title()
                            : active ? "§7Termine-la ou confirme son abandon." : "§7Une quête active par période.");
        }
        if (confirmation != null && confirmation.equals(activeId)) {
            setItem(48, Material.RED_DYE, "§cConfirmer l’abandon",
                    "§7Quête perdue jusqu’au renouvellement.",
                    "§7La série complète ne sera plus possible.");
            setItem(50, Material.LIME_DYE, "§aConserver cette quête");
        } else {
            confirmation = null;
            setItem(48, feedback == null ? Material.BOOK : Material.OAK_SIGN,
                    feedback == null ? "§eUne quête active par période" : feedback,
                    busy ? "§fEn cours · " + current.title() : "§7Aucune quête en cours pour cette période.",
                    "§7Clique sur la quête active pour la gérer.",
                    "§bLes quêtes rares comptent pour /prestige.");
        }
        addNavigationBar(true, true);
    }

    @Override
    protected void handleClick(int slot) {
        var engine = plugin.getQuestEngine();
        deniedId = null;
        if (slot == 48 && confirmation != null) {
            feedback = engine.abandonSolo(player, confirmation)
                    ? "§eAbandonnée jusqu’au renouvellement" : "§cAbandon indisponible";
            player.sendMessage(feedback);
            confirmation = null;
        } else if (slot >= 0 && slot < quests.size() && slot < 45) {
            feedback = null;
            String id = quests.get(slot).id();
            confirmation = id.equals(engine.acceptedId(player.getUniqueId(), period)) ? id : null;
            if (confirmation == null && !engine.isCompleted(player.getUniqueId().toString(), id)) {
                QuestEngine.Acceptance result = engine.tryAcceptSolo(player, id);
                feedback = result.message;
                player.sendMessage(feedback + " §f· " + quests.get(slot).title());
                if (result == QuestEngine.Acceptance.BUSY) {
                    deniedId = id;
                    player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.45f, 1f);
                }
            }
        } else {
            confirmation = null;
        }
        init();
    }
}
