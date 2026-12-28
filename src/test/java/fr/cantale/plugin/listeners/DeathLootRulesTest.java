package fr.cantale.plugin.listeners;

import fr.cantale.plugin.world.WorldTopology;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DeathLootRulesTest {

    @Test
    void lootFollowsLocationAndContext() {
        assertEquals(DeathLootRules.Mode.KEEP,
                DeathLootRules.decide(WorldTopology.HUB, false, true, false, false));
        assertEquals(DeathLootRules.Mode.KEEP,
                DeathLootRules.decide(WorldTopology.WARZONE, true, true, false, false));
        assertEquals(DeathLootRules.Mode.TRANSFER_KILLER,
                DeathLootRules.decide(WorldTopology.WARZONE, false, true, false, false));
        assertEquals(DeathLootRules.Mode.DROP_PROTECTED,
                DeathLootRules.decide(WorldTopology.WARZONE, false, false, false, false));
        assertEquals(DeathLootRules.Mode.TRANSFER_KILLER,
                DeathLootRules.decide(WorldTopology.FACTIONS, false, true, true, true));
        assertEquals(DeathLootRules.Mode.DROP_PROTECTED,
                DeathLootRules.decide(WorldTopology.FACTIONS, false, true, true, false));
        assertEquals(DeathLootRules.Mode.DROP_PROTECTED,
                DeathLootRules.decide(WorldTopology.RESOURCES, false, true, false, false));
    }
}
