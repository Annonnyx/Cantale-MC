package fr.cantale.plugin.ui.inventory;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuIconsTest {
    @Test void examplesFromInventoriesUseItemsInsteadOfPaper() {
        assertEquals("VINDICATOR_SPAWN_EGG", MenuIcons.materialName("mobs", "VINDICATOR"));
        assertEquals("TORCHFLOWER", MenuIcons.materialName("crops", "TORCHFLOWER"));
        assertEquals("PITCHER_PLANT", MenuIcons.materialName("crops", "PITCHER_CROP"));
        assertEquals("CHORUS_FRUIT", MenuIcons.materialName("crops", "CHORUS"));
        assertEquals("COCOA_BEANS", MenuIcons.materialName("crops", "COCOA"));
        assertEquals("NETHER_QUARTZ_ORE", MenuIcons.materialName("mining", "QUARTZ"));
        assertEquals("NETHER_GOLD_ORE", MenuIcons.materialName("mining", "NETHER_GOLD"));
        assertEquals("ANCIENT_DEBRIS", MenuIcons.materialName("mining", "ANCIENT_DEBRIS"));
        assertEquals("DIAMOND_ORE", MenuIcons.materialName("mining", "DIAMOND"));
    }
}
