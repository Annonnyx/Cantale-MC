package fr.cantale.plugin.listeners;

import fr.cantale.plugin.teleport.WarpManager;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.potion.PotionEffectType;
import net.kyori.adventure.text.Component;

/** La zone interdit les attaques dans les deux sens, sans activer le PvP ailleurs. */
public final class WarpPvpListener implements Listener {
    private final WarpManager warps;

    private final fr.cantale.plugin.combattant.CombattantManager fighters;
    public WarpPvpListener(WarpManager warps, fr.cantale.plugin.combattant.CombattantManager fighters) {
        this.warps = warps;
        this.fighters = fighters;
    }

    private boolean protectedPair(Player attacker, Player victim) {
        return !victim.equals(attacker) && !fighters.allowed(attacker,victim) && (warps.isPvpProtected(victim.getLocation())
                || warps.isPvpProtected(attacker.getLocation()));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void damage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        Entity source = event.getDamageSource().getCausingEntity();
        if (source instanceof Tameable pet && pet.getOwner() instanceof Player owner) source = owner;
        if (event.getDamager() instanceof Projectile shot && shot.getShooter() instanceof Player shooter) source = shooter;
        if (source instanceof Player attacker && protectedPair(attacker, victim)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void launch(ProjectileLaunchEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player shooter) || fighters.fighting(shooter) || !warps.isPvpProtected(shooter.getLocation())) return;
        if (event.getEntity() instanceof ThrownPotion potion && potion.getEffects().stream()
                .anyMatch(effect -> effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL)) {
            event.setCancelled(true);
            return;
        }
        switch (event.getEntity().getType()) {
            case ARROW, SPECTRAL_ARROW, TRIDENT, WIND_CHARGE -> event.setCancelled(true);
            case FIREWORK_ROCKET -> {
                if (!shooter.isGliding()) event.setCancelled(true);
            }
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void splash(PotionSplashEvent event) {
        if (!(event.getPotion().getShooter() instanceof Player shooter)
                || event.getPotion().getEffects().stream().noneMatch(effect ->
                effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL)) return;
        for (var target : event.getAffectedEntities()) {
            if (target instanceof Player victim && protectedPair(shooter, victim)) event.setIntensity(victim, 0);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void cloud(AreaEffectCloudApplyEvent event) {
        var cloud = event.getEntity();
        if (!(cloud.getSource() instanceof Player shooter)) return;
        var base = cloud.getBasePotionType();
        if (java.util.stream.Stream.concat(cloud.getCustomEffects().stream(),
                base == null ? java.util.stream.Stream.empty() : base.getPotionEffects().stream())
                .noneMatch(effect -> effect.getType().getEffectCategory() == PotionEffectType.Category.HARMFUL)) return;
        event.getAffectedEntities().removeIf(target -> target instanceof Player victim && protectedPair(shooter, victim));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void move(PlayerMoveEvent event) {
        if (event.getTo() == null || !event.hasChangedPosition()) return;
        if (fighters.isCombattant(event.getPlayer().getUniqueId())) return;
        boolean inside = warps.isPvpProtected(event.getTo()) || fighters.protectedAt(event.getTo());
        if (inside != (warps.isPvpProtected(event.getFrom()) || fighters.protectedAt(event.getFrom())))
            event.getPlayer().sendActionBar(Component.text(inside ? "Zone sans PvP" : "Sortie de la zone sans PvP"));
    }
}
