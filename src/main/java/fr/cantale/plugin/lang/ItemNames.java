package fr.cantale.plugin.lang;

import java.util.Locale;
import java.util.Map;

/** Noms français du catalogue Cantale, même si le client joue en anglais. */
public final class ItemNames {
    private ItemNames() {}

    public static String french(String key) {
        return switch (key) {
            case "ANCIENT_DEBRIS" -> "Débris antiques";
            case "ARROW" -> "Flèche";
            case "BAMBOO" -> "Bambou";
            case "BEE" -> "Abeille";
            case "BEETROOT" -> "Betterave";
            case "BLAZE" -> "Blaze";
            case "BLAZE_ROD" -> "Bâton de Blaze";
            case "BOGGED" -> "Embourbé";
            case "BONE" -> "Os";
            case "BOW" -> "Arc";
            case "BREAD" -> "Pain";
            case "BREEZE" -> "Breeze";
            case "BROWN_MUSHROOM" -> "Champignon brun";
            case "CACTUS" -> "Cactus";
            case "CARROT" -> "Carotte";
            case "CAVE_SPIDER" -> "Araignée venimeuse";
            case "CHICKEN" -> "Poulet";
            case "CHORUS" -> "Chorus";
            case "CHORUS_FRUIT" -> "Fruit de chorus";
            case "COAL" -> "Charbon";
            case "COBBLESTONE" -> "Pierres";
            case "COBWEB" -> "Toile d’araignée";
            case "COCOA" -> "Cacao";
            case "COCOA_BEANS" -> "Fèves de cacao";
            case "COMPARATOR" -> "Comparateur";
            case "COOKED_BEEF" -> "Steak";
            case "COOKED_CHICKEN" -> "Poulet rôti";
            case "COOKED_COD" -> "Morue cuite";
            case "COOKED_MUTTON" -> "Mouton cuit";
            case "COOKED_PORKCHOP" -> "Côtelette de porc cuite";
            case "COOKED_RABBIT" -> "Lapin cuit";
            case "COOKED_SALMON" -> "Saumon cuit";
            case "COPPER" -> "Cuivre";
            case "COPPER_INGOT" -> "Lingot de cuivre";
            case "COW" -> "Vache";
            case "CREEPER" -> "Creeper";
            case "CRIMSON_FUNGUS" -> "Champignon carmin";
            case "CROSSBOW" -> "Arbalète";
            case "DIAMOND" -> "Diamant";
            case "DIRT" -> "Terre";
            case "DISPENSER" -> "Distributeur";
            case "DROPPER" -> "Droppeur";
            case "DROWNED" -> "Noyé";
            case "EGG" -> "Œuf";
            case "ELDER_GUARDIAN" -> "Grand gardien";
            case "ELYTRA" -> "Élytres";
            case "EMERALD" -> "Émeraude";
            case "ENDERMAN" -> "Enderman";
            case "ENDERMITE" -> "Endermite";
            case "ENDER_EYE" -> "Œil de l’Ender";
            case "ENDER_PEARL" -> "Perle de l’Ender";
            case "END_CRYSTAL" -> "Cristal de l’End";
            case "EVOKER" -> "Évocateur";
            case "FEATHER" -> "Plume";
            case "FLINT_AND_STEEL" -> "Briquet";
            case "GHAST" -> "Ghast";
            case "GHAST_TEAR" -> "Larme de Ghast";
            case "GLASS" -> "Verre";
            case "GLOW_BERRIES" -> "Baies lumineuses";
            case "GLOW_INK_SAC" -> "Poche d’encre luisante";
            case "GOAT" -> "Chèvre";
            case "GOLD" -> "Or";
            case "GOLDEN_APPLE" -> "Pomme dorée";
            case "GOLD_INGOT" -> "Lingot d’or";
            case "GRAVEL" -> "Gravier";
            case "GUARDIAN" -> "Gardien";
            case "HOGLIN" -> "Hoglin";
            case "HONEYCOMB" -> "Rayon de miel";
            case "HONEY_BOTTLE" -> "Fiole de miel";
            case "HOPPER" -> "Entonnoir";
            case "HUSK" -> "Zombie momifié";
            case "INK_SAC" -> "Poche d’encre";
            case "IRON" -> "Fer";
            case "IRON_GOLEM" -> "Golem de fer";
            case "IRON_INGOT" -> "Lingot de fer";
            case "KELP" -> "Algues";
            case "LAPIS" -> "Lapis-lazuli";
            case "LAPIS_LAZULI" -> "Lapis-lazuli";
            case "LEATHER" -> "Cuir";
            case "MAGMA_CREAM" -> "Crème de magma";
            case "MAGMA_CUBE" -> "Cube de magma";
            case "MELON" -> "Pastèque";
            case "MELON_SLICE" -> "Tranche de pastèque";
            case "MOOSHROOM" -> "Champimeuh";
            case "NAUTILUS_SHELL" -> "Coquille de nautile";
            case "NETHERITE_BLOCK" -> "Bloc de netherite";
            case "NETHERITE_INGOT" -> "Lingot de netherite";
            case "NETHERITE_SCRAP" -> "Fragment de netherite";
            case "NETHERRACK" -> "Roche du Nether";
            case "NETHER_GOLD" -> "Or du Nether";
            case "NETHER_WART" -> "Verrues du Nether";
            case "OBSERVER" -> "Observateur";
            case "OBSIDIAN" -> "Obsidienne";
            case "PHANTOM" -> "Phantom";
            case "PHANTOM_MEMBRANE" -> "Membrane de Phantom";
            case "PIG" -> "Cochon";
            case "PIGLIN" -> "Piglin";
            case "PIGLIN_BRUTE" -> "Piglin barbare";
            case "PILLAGER" -> "Pillard";
            case "PISTON" -> "Piston";
            case "PITCHER_CROP" -> "Plante carnivore";
            case "POTATO" -> "Pomme de terre";
            case "PRISMARINE_CRYSTALS" -> "Cristaux de prismarine";
            case "PRISMARINE_SHARD" -> "Éclat de prismarine";
            case "PUMPKIN" -> "Citrouille";
            case "QUARTZ" -> "Quartz";
            case "RABBIT" -> "Lapin";
            case "RABBIT_FOOT" -> "Patte de lapin";
            case "RABBIT_HIDE" -> "Peau de lapin";
            case "RAVAGER" -> "Ravageur";
            case "REDSTONE" -> "Redstone";
            case "RED_MUSHROOM" -> "Champignon rouge";
            case "RED_SAND" -> "Sable rouge";
            case "REPEATER" -> "Répéteur";
            case "ROTTEN_FLESH" -> "Chair putréfiée";
            case "SANDSTONE" -> "Grès";
            case "SHEEP" -> "Mouton";
            case "SHIELD" -> "Bouclier";
            case "SHULKER" -> "Shulker";
            case "SHULKER_BOX" -> "Boîte de Shulker";
            case "SHULKER_SHELL" -> "Carapace de Shulker";
            case "SILVERFISH" -> "Poisson d’argent";
            case "SKELETON" -> "Squelette";
            case "SLIME" -> "Slime";
            case "SLIME_BALL" -> "Boule de Slime";
            case "SPECTRAL_ARROW" -> "Flèche spectrale";
            case "SPIDER" -> "Araignée";
            case "SPIDER_EYE" -> "Œil d’araignée";
            case "SQUID" -> "Poulpe";
            case "STICKY_PISTON" -> "Piston collant";
            case "STONE" -> "Roche";
            case "STRAY" -> "Vagabond";
            case "STRING" -> "Ficelle";
            case "SUGAR_CANE" -> "Canne à sucre";
            case "SWEET_BERRIES" -> "Baies sucrées";
            case "TNT" -> "TNT";
            case "TORCHFLOWER" -> "Fleur-torche";
            case "VEX" -> "Vex";
            case "VINDICATOR" -> "Vindicateur";
            case "WARDEN" -> "Warden";
            case "WARPED_FUNGUS" -> "Champignon biscornu";
            case "WHEAT" -> "Blé";
            case "WHITE_BED" -> "Lit blanc";
            case "WITCH" -> "Sorcière";
            case "WITHER_SKELETON" -> "Wither squelette";
            case "WITHER_SKELETON_SKULL" -> "Crâne de Wither squelette";
            case "ZOGLIN" -> "Zoglin";
            case "ZOMBIE" -> "Zombie";
            case "ZOMBIE_VILLAGER" -> "Zombie villageois";
            case "ZOMBIFIED_PIGLIN" -> "Piglin zombifié";
            default -> variant(key);
        };
    }

    private static final Map<String, String> COLORS = Map.ofEntries(
            Map.entry("WHITE", "blanc"), Map.entry("BLACK", "noir"), Map.entry("RED", "rouge"),
            Map.entry("GREEN", "vert"), Map.entry("LIME", "vert clair"), Map.entry("BLUE", "bleu"),
            Map.entry("LIGHT_BLUE", "bleu clair"), Map.entry("CYAN", "cyan"), Map.entry("PINK", "rose"),
            Map.entry("MAGENTA", "magenta"), Map.entry("PURPLE", "violet"), Map.entry("ORANGE", "orange"),
            Map.entry("LIGHT_GRAY", "gris clair"), Map.entry("GRAY", "gris"), Map.entry("YELLOW", "jaune"),
            Map.entry("BROWN", "marron"));
    private static final Map<String, String> WOODS = Map.ofEntries(
            Map.entry("OAK", "de chêne"), Map.entry("DARK_OAK", "de chêne noir"),
            Map.entry("PALE_OAK", "de chêne pâle"), Map.entry("BIRCH", "de bouleau"),
            Map.entry("JUNGLE", "d’acajou"), Map.entry("SPRUCE", "de sapin"),
            Map.entry("CHERRY", "de cerisier"), Map.entry("ACACIA", "d’acacia"),
            Map.entry("BAMBOO", "de bambou"), Map.entry("MANGROVE", "de palétuvier"),
            Map.entry("CRIMSON", "du Nether carmin"), Map.entry("WARPED", "du Nether biscornu"));

    private static String variant(String key) {
        int separator = key.indexOf('_');
        if (separator > 0) {
            String material = switch (key.substring(0, separator)) {
                case "WOODEN" -> "bois";
                case "STONE" -> "pierre";
                case "IRON" -> "fer";
                case "COPPER" -> "cuivre";
                case "GOLDEN" -> "or";
                case "DIAMOND" -> "diamant";
                case "NETHERITE" -> "netherite";
                case "LEATHER" -> "cuir";
                default -> null;
            };
            String part = switch (key.substring(separator + 1)) {
                case "SWORD" -> "Épée";
                case "AXE" -> "Hache";
                case "PICKAXE" -> "Pioche";
                case "HOE" -> "Houe";
                case "SHOVEL" -> "Pelle";
                case "SPEAR" -> "Lance";
                case "HELMET" -> "Casque";
                case "CHESTPLATE" -> "Plastron";
                case "LEGGINGS" -> "Jambières";
                case "BOOTS" -> "Bottes";
                default -> null;
            };
            if (material != null && part != null) return part + " en " + material;
        }
        for (var entry : COLORS.entrySet()) {
            String prefix = entry.getKey() + "_";
            if (!key.startsWith(prefix)) continue;
            String material = switch (key.substring(prefix.length())) {
                case "CONCRETE" -> "Béton";
                case "CONCRETE_POWDER" -> "Poudre de béton";
                case "TERRACOTTA" -> "Terre cuite";
                case "GLAZED_TERRACOTTA" -> "Terre cuite émaillée";
                case "WOOL" -> "Laine";
                default -> null;
            };
            if (material != null) return material + " (" + entry.getValue() + ")";
        }
        boolean stripped = key.startsWith("STRIPPED_");
        String raw = stripped ? key.substring("STRIPPED_".length()) : key;
        int split = raw.lastIndexOf('_');
        if (split > 0) {
            String wood = WOODS.get(raw.substring(0, split));
            String kind = switch (raw.substring(split + 1)) {
                case "LOG" -> stripped ? "Bûche écorcée" : "Bûche";
                case "WOOD" -> stripped ? "Bois écorcé" : "Bois";
                case "STEM" -> stripped ? "Tige dénudée" : "Tige";
                case "HYPHAE" -> stripped ? "Hyphes dénudées" : "Hyphes";
                case "PLANKS" -> "Planches";
                default -> null;
            };
            if (wood != null && kind != null) return kind + " " + wood;
        }
        // Un article ajouté par configuration reste identifiable.
        return key.isEmpty() ? "Objet" : key.charAt(0) + key.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
