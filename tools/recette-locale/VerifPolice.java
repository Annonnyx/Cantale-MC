import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.cantale.plugin.ui.inventory.MenuText;
import javax.imageio.ImageIO;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipFile;

/** Mesure indicative avec la police bitmap du client local, sans démarrer Minecraft. */
class VerifPolice {
    private static Map<Integer, Integer> readWidths(ZipFile client) throws Exception {
        var widths = new HashMap<Integer, Integer>();
        var definition = client.getEntry("assets/minecraft/font/include/default.json");
        JsonObject font;
        try (var reader = new InputStreamReader(client.getInputStream(definition), StandardCharsets.UTF_8)) {
            font = JsonParser.parseReader(reader).getAsJsonObject();
        }
        for (var entry : font.getAsJsonArray("providers")) {
            var provider = entry.getAsJsonObject();
            if (!"bitmap".equals(provider.get("type").getAsString())) continue;
            String texture = provider.get("file").getAsString().replace(":", "/textures/");
            var rows = provider.getAsJsonArray("chars");
            try (var input = client.getInputStream(client.getEntry("assets/" + texture))) {
                var image = ImageIO.read(input);
                int height = image.getHeight() / rows.size();
                float scale = (provider.has("height") ? provider.get("height").getAsInt() : 8) / (float) height;
                for (int row = 0; row < rows.size(); row++) {
                    int[] points = rows.get(row).getAsString().codePoints().toArray();
                    int cell = image.getWidth() / points.length;
                    for (int col = 0; col < points.length; col++) {
                        int occupied = 0;
                        for (int x = 0; x < cell; x++) {
                            for (int y = 0; y < height; y++) {
                                if ((image.getRGB(col * cell + x, row * height + y) >>> 24) != 0) occupied = x + 1;
                            }
                        }
                        if (occupied > 0) widths.putIfAbsent(points[col], Math.round(occupied * scale) + 1);
                    }
                }
            }
        }
        widths.put(32, 4);
        return widths;
    }

    static int width(Map<Integer, Integer> widths, String text) {
        // Approximation pour les caractères historiques servis par une autre police.
        return text.replaceAll("§.", "").codePoints().map(c -> widths.getOrDefault(c, 9)).sum();
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Arguments attendus <client.jar> <pack.zip>");
        try (var client = new ZipFile(args[0]); var pack = new ZipFile(args[1])) {
            if (pack.stream().anyMatch(f -> f.getName().contains("/font/")))
                throw new IllegalArgumentException("Pack avec sa propre police, mesure vanilla non applicable");
            var widths = readWidths(client);
            int shop = width(widths, MenuText.categoryTitle("&7Blocs & Matériaux"));
            int previous = 2 * width(widths, "Bénédiction Rare (5000 Cantox) + 1 item(s)");
            int subtitle = 2 * width(widths, MenuText.rewardSubtitle("Bénédiction Rare"));
            System.out.printf("Boutique %d → %d / 160. Sous-titre %d → %d%n",
                    width(widths, "[Cantale] Shop — Blocs & Matériaux"), shop, previous, subtitle);
            for (int gui = 1; gui <= 4; gui++) {
                int w = Math.ceilDiv(1022, gui), h = Math.ceilDiv(664, gui);
                System.out.printf("Zoom %d · %d × %d · disponible %s · dépassement avant %s · après %s%n",
                        gui, w, h, w >= 320 && h >= 240, previous > w, subtitle > w);
            }
            String sample = "Blé Fleur-torche Accepter Quêtes Royaume Refus Fermer Actualiser Pierres";
            var missing = sample.codePoints().filter(c -> !widths.containsKey(c)).distinct().boxed().toList();
            if (!missing.isEmpty()) throw new AssertionError("Glyphes absents de l’échantillon " + missing);
            if (shop > 160 || subtitle > 288) throw new AssertionError("Titre trop long");
        }
    }
}
