package fr.cantale.plugin.custom;

import org.bukkit.block.BlockFace;
import java.util.ArrayList;
import java.util.List;

/** Un carré impair, centré sur le bloc ciblé. Le centre appartient à la casse vanilla. */
public final class MiningPlane {
    private MiningPlane() {}
    public record Offset(int x, int y, int z) {}

    static BlockFace fallback(float yaw, float pitch) {
        if (Math.abs(pitch) > 45) return pitch > 0 ? BlockFace.UP : BlockFace.DOWN;
        return switch (Math.floorMod(Math.round(yaw / 90), 4)) {
            case 0 -> BlockFace.NORTH;
            case 1 -> BlockFace.EAST;
            case 2 -> BlockFace.SOUTH;
            default -> BlockFace.WEST;
        };
    }

    public static List<Offset> neighbors(int side, BlockFace face) {
        if (side < 1 || side > 7 || side % 2 == 0) throw new IllegalArgumentException("Taille de Pickantaxe");
        int half = side / 2;
        List<Offset> result = new ArrayList<>(side * side - 1);
        for (int i = -half; i <= half; i++) {
            for (int j = -half; j <= half; j++) {
                if (i == 0 && j == 0) continue;
                result.add(switch (face) {
                    case UP, DOWN -> new Offset(i, 0, j);
                    case NORTH, SOUTH -> new Offset(i, j, 0);
                    case EAST, WEST -> new Offset(0, j, i);
                    default -> throw new IllegalArgumentException("Face de bloc attendue");
                });
            }
        }
        return result;
    }
}
