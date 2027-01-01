package fr.cantale.plugin.npc;

/** Demi-cercle tourné vers le centre du spawn, sans file arrière masquée. */
public record HubLayout(int dx, int dz) {
    public static HubLayout position(int index) {
        return switch (index) {
            case 0 -> new HubLayout(-8, 12);
            case 1 -> new HubLayout(-3, 14);
            case 2 -> new HubLayout(3, 14);
            case 3 -> new HubLayout(8, 12);
            case 4 -> new HubLayout(-14, 3);
            case 5 -> new HubLayout(-12, 8);
            case 6 -> new HubLayout(12, 8);
            case 7 -> new HubLayout(14, 3);
            default -> throw new IllegalArgumentException("Position de PNJ inconnue");
        };
    }

    public float yaw() { return (float) Math.toDegrees(Math.atan2(dx, -dz)); }
}
