package fr.cantale.plugin.combattant;

import com.google.gson.Gson;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import java.util.*;

/** Le reçu et l'inventaire sont enregistrés dans le même fichier joueur par Paper. */
public record FighterState(String contents, int slot, GameMode mode, UUID world, Arena.Point origin,
                    double health, double absorption, int food, float saturation, float exhaustion,
                    int level, float exp, int total, List<Effect> effects) {
    private static final Gson JSON = new Gson();
    record Effect(String type,int duration,int amplifier,boolean ambient,boolean particles,boolean icon) {
        Effect(PotionEffect e) {
            this(e.getType().getKey().toString(),e.getDuration(),e.getAmplifier(),e.isAmbient(),e.hasParticles(),e.hasIcon());
        }
        PotionEffect restore() {
            var effect = Objects.requireNonNull(Registry.MOB_EFFECT.get(Objects.requireNonNull(NamespacedKey.fromString(type))));
            return new PotionEffect(effect,duration,amplifier,ambient,particles,icon);
        }
    }

    static Arena.Point point(Location loc) {
        return new Arena.Point(loc.getX(),loc.getY(),loc.getZ(),loc.getYaw(),loc.getPitch());
    }

    static Location location(World world,Arena.Point point) {
        return new Location(world,point.x(),point.y(),point.z(),point.yaw(),point.pitch());
    }

    static String encode(Player p) {
        return Base64.getEncoder().encodeToString(ItemStack.serializeItemsAsBytes(p.getInventory().getContents()));
    }

    static ItemStack[] decode(String text) {
        return ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(text));
    }

    public static void save(Player p, NamespacedKey key) {
        var data = p.getPersistentDataContainer();
        if (data.has(key)) throw new IllegalStateException("Restauration déjà en attente.");
        var state = new FighterState(encode(p),p.getInventory().getHeldItemSlot(),p.getGameMode(),p.getWorld().getUID(),
                point(p.getLocation()),p.getHealth(),p.getAbsorptionAmount(),p.getFoodLevel(),p.getSaturation(),
                p.getExhaustion(),p.getLevel(),p.getExp(),p.getTotalExperience(),
                p.getActivePotionEffects().stream().map(Effect::new).toList());
        // Un tableau d'octets évite la limite des chaînes NBT pour les livres et les shulkers.
        data.set(key,PersistentDataType.BYTE_ARRAY,JSON.toJson(state).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        p.saveData();
    }

    public static void cleanse(Player p) {
        for (var effect : p.getActivePotionEffects()) p.removePotionEffect(effect.getType());
        p.setFireTicks(0);
        p.setFreezeTicks(0);
        p.setFallDistance(0);
        p.setAbsorptionAmount(0);
    }

    static double maximum(Player p) {
        return Objects.requireNonNull(p.getAttribute(Attribute.MAX_HEALTH)).getValue();
    }

    public static Location restore(Player p, NamespacedKey key) {
        var data = p.getPersistentDataContainer();
        byte[] receipt = data.get(key,PersistentDataType.BYTE_ARRAY);
        if (receipt == null) throw new IllegalStateException("Sauvegarde manquante.");
        FighterState state = JSON.fromJson(new String(receipt,java.nio.charset.StandardCharsets.UTF_8),FighterState.class);
        ItemStack[] items = decode(state.contents);
        var effects = state.effects.stream().map(Effect::restore).toList();
        if (items.length != p.getInventory().getContents().length) throw new IllegalStateException("Inventaire incompatible.");
        p.closeInventory();
        p.setItemOnCursor(null);
        cleanse(p);
        p.getInventory().setContents(items);
        p.getInventory().setHeldItemSlot(state.slot);
        p.setGameMode(state.mode);
        p.addPotionEffects(effects);
        p.setHealth(Math.clamp(state.health,0.01,maximum(p)));
        p.setAbsorptionAmount(state.absorption);
        p.setFoodLevel(state.food);
        p.setSaturation(state.saturation);
        p.setExhaustion(state.exhaustion);
        p.setLevel(state.level);
        p.setExp(state.exp);
        p.setTotalExperience(state.total);
        data.remove(key);
        World target = Bukkit.getWorld(state.world);
        return target == null ? p.getWorld().getSpawnLocation() : location(target,state.origin);
    }
}
