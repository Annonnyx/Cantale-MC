package fr.cantale.plugin.combattant;

import java.util.*;

/** Coordonnées de blocs inclusives. La fosse et les tribunes ont des volumes indépendants. */
public record Arena(String name, UUID world, Box pit, Box audience, Map<String,Point> spawns, String kit) {
    public record Point(double x, double y, double z, float yaw, float pitch) {}

    public record Box(int x1,int y1,int z1,int x2,int y2,int z2) {
        public Box {
            if (x1 > x2 || y1 > y2 || z1 > z2) throw new IllegalArgumentException("Volume inversé.");
        }

        public static Box between(int ax,int ay,int az,int bx,int by,int bz) {
            return new Box(Math.min(ax,bx),Math.min(ay,by),Math.min(az,bz),
                    Math.max(ax,bx),Math.max(ay,by),Math.max(az,bz));
        }

        /** Deux coins au niveau du sol donnent douze blocs de hauteur par défaut. */
        public Box withDefaultHeight() {
            return y1==y2 ? new Box(x1,y1,z1,x2,y1+11,z2) : this;
        }

        public Box expand(int margin) {
            return new Box(x1-margin,y1-margin,z1-margin,x2+margin,y2+margin,z2+margin);
        }

        public boolean contains(double x,double y,double z) {
            return x >= x1 && x < x2+1.0 && y >= y1 && y < y2+1.0 && z >= z1 && z < z2+1.0;
        }

        public boolean covers(Box other) {
            return contains(other.x1,other.y1,other.z1) && contains(other.x2,other.y2,other.z2);
        }

        public boolean overlaps(Box other) {
            return x1<=other.x2 && x2>=other.x1 && y1<=other.y2 && y2>=other.y1 && z1<=other.z2 && z2>=other.z1;
        }

        public String describe() { return x1+" "+y1+" "+z1+" → "+x2+" "+y2+" "+z2; }
    }

    public Arena {
        if (!valid(name) || world == null) throw new IllegalArgumentException("Nom ou monde invalide.");
        if (pit.x2-pit.x1<2 || pit.z2-pit.z1<2 || pit.y2-pit.y1<2)
            throw new IllegalArgumentException("Sélectionne au moins 3 × 3 × 3 blocs, hauteur incluse.");
        if (!audience.covers(pit)) throw new IllegalArgumentException("La zone publique doit englober toute la fosse.");
        for (Point point : spawns.values())
            if (!pit.contains(point.x,point.y,point.z)) throw new IllegalArgumentException("Le départ doit être dans la fosse.");
        spawns = Map.copyOf(spawns);
    }

    public static boolean valid(String name) { return name != null && name.matches("[a-zA-Z0-9_-]{1,32}"); }

    public boolean overlaps(Arena other) {
        return world.equals(other.world) && audience.overlaps(other.audience);
    }

    public Arena withAudience(Box box) { return new Arena(name,world,pit,box,spawns,kit); }
    public Arena withKit(String encoded) { return new Arena(name,world,pit,audience,spawns,encoded); }
    public Arena withSpawn(String team,Point point) {
        var next = new HashMap<>(spawns);
        next.put(team,point);
        return new Arena(name,world,pit,audience,next,kit);
    }
}
