package fr.cantale.plugin.world;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BuildBorderTest {
    @Test void expandsOnlyOnNewGroupsAndKeepsUnlockedLand() {
        var b = BuildBorder.DEFAULT;
        assertEquals(2048, b.target(0));
        assertEquals(2048, b.target(5));
        assertEquals(2560, b.target(6));
        assertEquals(2560, b.growth(2560, 1));
        assertEquals(8192, b.target(Integer.MAX_VALUE));
    }

    @Test void manualSizeAndLimits() {
        assertEquals(4096, BuildBorder.fixed(4096).growth(4096, 300));
        assertEquals(2048, new BuildBorder(1024, 1024, 10, 4096).target(11));
        assertThrows(IllegalArgumentException.class, () -> BuildBorder.fixed(10));
        assertThrows(IllegalArgumentException.class, () -> new BuildBorder(1024, 512, 0, 4096));
        assertThrows(IllegalArgumentException.class, () -> new BuildBorder(2048, 512, 3, 1024));
    }
}
