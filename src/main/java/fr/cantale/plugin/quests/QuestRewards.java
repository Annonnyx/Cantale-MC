package fr.cantale.plugin.quests;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.crate.CrateType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class QuestRewards {

    private QuestRewards() {}

    static void notify(CantalePlugin plugin,Player player,String message){
        if(plugin.getClientMapBridge()==null || !plugin.getClientMapBridge().notice(player,message,false))
            player.sendMessage(message);
    }

    public static void givePeriodKey(CantalePlugin plugin, Player player, QuestPeriod period) {
        CrateType type = switch (period) {
            case DAILY -> CrateType.RARE;
            case WEEKLY -> CrateType.EPIC;
            case MONTHLY -> CrateType.EPIC;
            case SEASONAL -> CrateType.MYTHIC;
        };
        giveCrate(plugin, player, type);
    }

    public static void giveCrate(CantalePlugin plugin, Player player, CrateType type) {
        ItemStack key = plugin.getCrateManager().createCrateItem(type);
        fr.cantale.plugin.crate.RewardReserve.give(plugin,player,"Quête",java.util.List.of(key));
        notify(plugin,player,"§8[§6Quêtes§8] §aTu reçois : §r" + type.getItemName());
    }
}
