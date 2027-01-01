package fr.cantale.plugin.world;

/** Dimensions en blocs de côté. Le premier groupe de joueurs dispose de la taille initiale. */
public record BuildBorder(int initial, int step, int group, int maximum) {
    public static final BuildBorder DEFAULT = new BuildBorder(2048, 512, 5, 8192);

    public BuildBorder {
        if (initial < 512 || maximum < initial || maximum > 60000 || step < 0 || step > 60000
                || group < 1 || group > 10000 || (step == 0 && maximum != initial)) {
            throw new IllegalArgumentException("Tailles de 512 à 60 000, pas positif, groupe de 1 à 10 000 joueurs.");
        }
    }

    public static BuildBorder fixed(int size) { return new BuildBorder(size, 0, 1, size); }

    public int target(int online) {
        long groups = (Math.max(1, online) - 1L) / group;
        return (int) Math.min(maximum, initial + groups * step);
    }

    public int growth(int current, int online) {
        return step == 0 ? initial : Math.max(current, target(online));
    }
}
