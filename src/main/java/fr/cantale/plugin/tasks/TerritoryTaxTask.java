package fr.cantale.plugin.tasks;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.TerritoryTaxManager;
import org.bukkit.scheduler.BukkitRunnable;

public class TerritoryTaxTask extends BukkitRunnable {

    private final TerritoryTaxManager taxManager;

    public TerritoryTaxTask(CantalePlugin plugin) {
        this.taxManager = new TerritoryTaxManager(plugin);
    }

    @Override
    public void run() {
        taxManager.collectTaxes();
    }
}
