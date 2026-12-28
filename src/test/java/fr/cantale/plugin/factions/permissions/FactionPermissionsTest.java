package fr.cantale.plugin.factions.permissions;

import fr.cantale.plugin.factions.FactionRank;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FactionPermissionsTest {

    @Test
    void veteranHasADefaultRow() {
        assertTrue(FactionPermissions.has(FactionRank.VETERAN, FactionPermission.BUILD));
        assertTrue(FactionPermissions.has(FactionRank.VETERAN, FactionPermission.SPAWNERS));
        assertFalse(FactionPermissions.has(FactionRank.VETERAN, FactionPermission.BANK_TAKE));
        assertFalse(FactionPermissions.has(FactionRank.RECRUIT, FactionPermission.BUILD));
        assertTrue(FactionPermissions.has(FactionRank.RECRUIT, FactionPermission.HOME_TP));
        assertTrue(FactionPermissions.has(FactionRank.LEADER, FactionPermission.SET_PERMS));
        assertFalse(FactionPermissions.has(FactionRank.LEADER, FactionPermission.RAID));
    }
}
