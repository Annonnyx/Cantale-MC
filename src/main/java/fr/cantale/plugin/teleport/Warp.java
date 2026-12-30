package fr.cantale.plugin.teleport;

import org.bukkit.Location;

public class Warp {
    private int id;
    private final String name;
    private final Location location;
    private final boolean isEvent;
    private final boolean isActive;
    private final int pvpRadius;
    public static final int MAX_RADIUS = 512;
    private final long createdAt;

    public Warp(int id, String name, Location location, boolean isEvent, boolean isActive, long createdAt) {
        this(id, name, location, isEvent, isActive, createdAt, 0);
    }

    public Warp(int id, String name, Location location, boolean isEvent, boolean isActive, long createdAt, int radius) {
        if (radius < 0 || radius > MAX_RADIUS) throw new IllegalArgumentException("Rayon hors limites");
        this.pvpRadius = radius;
        this.id = id;
        this.name = name;
        this.location = location.clone();
        this.isEvent = isEvent;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    public Warp(String name, Location location, boolean isEvent) {
        this(0, name, location, isEvent, true, System.currentTimeMillis() / 1000);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location.clone();
    }

    public boolean isEvent() {
        return isEvent;
    }

    public boolean isActive() {
        return isActive;
    }

    public int getPvpRadius() { return pvpRadius; }

    public boolean protects(Location point) {
        if (!isActive || pvpRadius == 0 || point == null || !location.isWorldLoaded()
                || !point.isWorldLoaded() || !location.getWorld().equals(point.getWorld())) return false;
        return inside(pvpRadius, location.getX() - point.getX(), location.getZ() - point.getZ());
    }

    static boolean inside(int radius, double dx, double dz) {
        return radius > 0 && dx * dx + dz * dz <= radius * radius;
    }

    public Warp edited(Location spawn, boolean open, int radius) {
        return new Warp(id, name, spawn, isEvent, open, createdAt, radius);
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
