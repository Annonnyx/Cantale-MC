package fr.cantale.plugin.siege;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KingdomHeartReachTest {
    @Test void onlyIntactHeartInSameDimensionAndFourBlockCubeIsHit() {
        var heart = new KingdomHeartManager.Heart(1, "build", -12, 72, 32, 200, 200, 0, 0);
        assertTrue(heart.withinReach("build", -16, 76, 28));
        assertFalse(heart.withinReach("build", -17, 72, 32));
        assertFalse(heart.withinReach("build", -12, 77, 32));
        assertFalse(heart.withinReach("build", -12, 72, 27));
        assertFalse(heart.withinReach("warzone", -12, 72, 32));
        var destroyed = new KingdomHeartManager.Heart(1, "build", -12, 72, 32, 0, 200, 42, 900);
        assertFalse(destroyed.withinReach("build", -12, 72, 32));
    }
}
