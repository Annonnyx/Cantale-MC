package fr.cantale.plugin.custom;

import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class MiningPlaneTest {
    @Test void exactSouthWallInReport() {
        var wall = new HashSet<String>();
        for(int x=98;x<=102;x++)for(int y=-59;y<=-55;y++)wall.add(x+","+y+",103");
        assertTrue(wall.remove("100,-57,103"));
        for(var d:MiningPlane.neighbors(5,BlockFace.SOUTH))
            assertTrue(wall.remove((100+d.x())+","+(-57+d.y())+","+(103+d.z())));
        assertTrue(wall.isEmpty());
    }

    @Test void allSixFacesAndSizesSkipCenterAndStayInPlane() {
        for(int side:new int[]{1,3,5,7})for(var face:List.of(BlockFace.NORTH,BlockFace.SOUTH,BlockFace.UP,
                BlockFace.DOWN,BlockFace.EAST,BlockFace.WEST)) {
            var offsets=MiningPlane.neighbors(side,face);
            assertEquals(side*side-1,offsets.size());
            assertEquals(offsets.size(),new HashSet<>(offsets).size());
            for(var d:offsets){
                assertNotEquals(new MiningPlane.Offset(0,0,0),d);
                assertEquals(0,d.x()*face.getModX()+d.y()*face.getModY()+d.z()*face.getModZ());
                assertTrue(Math.max(Math.abs(d.x()), Math.max(Math.abs(d.y()),Math.abs(d.z())))<=side/2);
            }
        }
        assertThrows(IllegalArgumentException.class,()->MiningPlane.neighbors(4,BlockFace.NORTH));
    }

    @Test void viewFallback() {
        assertEquals(BlockFace.UP,MiningPlane.fallback(120,60));
        assertEquals(BlockFace.DOWN,MiningPlane.fallback(0,-46));
        assertEquals(BlockFace.WEST,MiningPlane.fallback(-90,0));
        assertEquals(BlockFace.EAST,MiningPlane.fallback(450,0));
        assertEquals(BlockFace.SOUTH,MiningPlane.fallback(180,0));
        assertEquals(BlockFace.NORTH,MiningPlane.fallback(359,0));
    }

    @Test void thresholdsOnlyIncreaseAndStopAtHundred() {
        int[] thresholds={4,5,24,25,74,75,99,100,101};
        int[] sharp={0,1,4,5,5,10,10,10,10};
        for(int i=0;i<thresholds.length;i++)
            assertEquals(sharp[i],CantalameManager.effectsAt(thresholds[i]).getOrDefault("sharpness",0));
        for(int i=1;i<=101;i++) {
            var next=CantalameManager.effectsAt(i);
            CantalameManager.effectsAt(i-1).forEach((key,level)->assertTrue(next.get(key)>=level));
        }
        assertEquals(5,CantalameManager.effectsAt(100).get("looting"));
        assertEquals(7,CantalameManager.effectsAt(100).get("unbreaking"));
        assertEquals(CantalameManager.effectsAt(100),CantalameManager.effectsAt(101));
    }
}
