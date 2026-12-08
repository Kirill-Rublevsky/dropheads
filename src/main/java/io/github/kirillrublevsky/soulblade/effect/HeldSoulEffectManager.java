package io.github.kirillrublevsky.soulblade.effect;

import io.github.kirillrublevsky.soulblade.item.SoulbladeItemFactory;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

public final class HeldSoulEffectManager implements AutoCloseable {
    private final Plugin plugin;
    private final SoulbladeItemFactory items;
    private BukkitTask task;
    private int auraFrame;
    private long intervalTicks;
    private long soundElapsed;
    private long auraElapsed;

    public HeldSoulEffectManager(Plugin plugin, SoulbladeItemFactory items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void start() {
        FileConfiguration config = plugin.getConfig();
        if (!config.getBoolean("effects.held-souls.enabled", true)) return;
        intervalTicks = Math.max(2L, config.getLong("effects.held-souls.interval-ticks", 10L));
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, intervalTicks, intervalTicks);
    }

    private void tick() {
        FileConfiguration config = plugin.getConfig();
        long step = Math.max(1L, config.getLong("effects.held-souls.kills-per-particle", 25_000L));
        int maximum = Math.max(1, config.getInt("effects.held-souls.max-particles", 40));
        double viewDistance = Math.max(1.0, config.getDouble("effects.held-souls.view-distance-blocks", 32.0));
        soundElapsed += intervalTicks;
        auraElapsed += intervalTicks;
        long soundInterval = Math.max(intervalTicks, config.getLong("effects.held-souls.sounds.interval-ticks", 100));
        long auraInterval = Math.max(intervalTicks, config.getLong("effects.held-souls.million-aura.interval-ticks", 40));
        boolean soundCycle = soundElapsed >= soundInterval;
        boolean auraCycle = auraElapsed >= auraInterval;

        for (Player holder : plugin.getServer().getOnlinePlayers()) {
            ItemStack held = holder.getInventory().getItemInMainHand();
            if (held.getType() != Material.NETHERITE_SWORD) continue; // Allocation-free fast path for ordinary items.
            var cachedKills = items.cachedKillsIfAuthentic(held);
            if (cachedKills.isEmpty()) continue;
            long kills = cachedKills.getAsLong();
            int amount = particleCount(kills, step, maximum);
            Location origin = handLocation(holder);
            for (Player viewer : holder.getWorld().getNearbyPlayers(origin, viewDistance)) {
                viewer.spawnParticle(Particle.SOUL, origin, amount, 0.14, 0.20, 0.14, 0.012);
            }
            if (soundCycle) playSoulSound(holder, config);
            if (auraCycle && kills >= 1_000_000L) spawnMillionAura(holder, viewDistance, config);
        }
        if (soundCycle) soundElapsed = 0;
        if (auraCycle) auraElapsed = 0;
        auraFrame = (auraFrame + 1) % 360;
    }

    private void playSoulSound(Player holder, FileConfiguration config) {
        if (!config.getBoolean("effects.held-souls.sounds.enabled", true)) return;
        double chance = Math.max(0, Math.min(1, config.getDouble("effects.held-souls.sounds.chance", 0.20)));
        if (ThreadLocalRandom.current().nextDouble() > chance) return;
        float volume = (float) Math.max(0, config.getDouble("effects.held-souls.sounds.volume", 0.22));
        float pitch = (float) Math.max(0.5, Math.min(2, config.getDouble("effects.held-souls.sounds.pitch", 0.75)));
        holder.getWorld().playSound(holder.getLocation(), Sound.BLOCK_SOUL_SAND_STEP, volume, pitch);
    }

    private void spawnMillionAura(Player holder, double viewDistance, FileConfiguration config) {
        if (!config.getBoolean("effects.held-souls.million-aura.enabled", true)) return;
        int points = Math.max(4, Math.min(32, config.getInt("effects.held-souls.million-aura.ring-particles", 12)));
        Location center = holder.getLocation().add(0, 0.18, 0);
        for (Player viewer : holder.getWorld().getNearbyPlayers(center, viewDistance)) {
            for (int i = 0; i < points; i++) {
                double angle = Math.PI * 2 * i / points + auraFrame * 0.14;
                Location point = center.clone().add(Math.cos(angle) * 0.72, 0.12 + Math.sin(angle * 2) * 0.10, Math.sin(angle) * 0.72);
                viewer.spawnParticle(Particle.SOUL_FIRE_FLAME, point, 1, 0, 0, 0, 0);
            }
            viewer.spawnParticle(Particle.PORTAL, center.clone().add(0, 0.9, 0), 8, 0.30, 0.55, 0.30, 0.02);
        }
    }

    private Location handLocation(Player player) {
        Location eye = player.getEyeLocation();
        Vector forward = eye.getDirection().normalize().multiply(0.55);
        Vector right = new Vector(-forward.getZ(), 0, forward.getX()).normalize().multiply(-0.22);
        return eye.add(forward).add(right).add(0, -0.42, 0);
    }

    public static int particleCount(long kills, long killsPerParticle, int maximum) {
        long safeKills = Math.max(0, kills);
        long safeStep = Math.max(1, killsPerParticle);
        int safeMaximum = Math.max(1, maximum);
        return (int) Math.min(safeMaximum, 1L + safeKills / safeStep);
    }

    @Override public void close() {
        if (task != null) task.cancel();
    }
}
