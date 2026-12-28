package fr.cantale.plugin.crate;

import fr.cantale.plugin.custom.CustomItemType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrateLootRulesTest {

    @Test
    void retiredItemsStayOutOfSeasonOneLoot() {
        assertTrue(CrateLootRules.isRetiredGameplayItem(CustomItemType.VIE));
        assertTrue(CrateLootRules.isRetiredGameplayItem(CustomItemType.RUNE_FORTIFICATION));
        assertFalse(CrateLootRules.isRetiredGameplayItem(CustomItemType.CANTALAME));
        assertEquals(0, CrateLootRules.defaultCouronnes(CrateType.VOTE));
        assertEquals(3, CrateLootRules.defaultCouronnes(CrateType.MYTHIC));
        assertEquals(5, CrateLootRules.defaultCouronnes(CrateType.LEGENDARY));
        assertFalse(CrateLootRules.isRetiredGameplayItem(CustomItemType.STATIO_LYTRAS));
    }
}
