package fr.cantale.plugin.teleport;

import org.junit.jupiter.api.Test;
import org.bukkit.Location;
import static org.junit.jupiter.api.Assertions.*;

class WarpTest {
    @Test void circleIncludesBoundaryAndCanBeDisabled() {
        assertTrue(Warp.inside(5, 3, -4));
        assertFalse(Warp.inside(5, 3, -4.01));
        assertFalse(Warp.inside(0, 0, 0));
        assertFalse(Warp.inside(5, 5, 5));
    }

    @Test void editingPreservesIdentityAndDoesNotMutatePendingDestination() {
        var old = new Warp(42, "Demo", new Location(null, 1, 2, 3), true, true, 10, 5);
        var loc = new Location(null, 4, 5, 6, 25, 30);
        var next = old.edited(loc, false, 32);
        loc.setX(7);
        assertEquals(1, old.getLocation().getX());
        assertEquals(4, next.getLocation().getX());
        assertEquals(25, next.getLocation().getYaw());
        assertEquals(42, next.getId());
        assertTrue(old.isActive());
        assertFalse(next.isActive());
        assertEquals(32, next.getPvpRadius());
        assertThrows(IllegalArgumentException.class, () -> old.edited(loc, true, 513));
    }
}
