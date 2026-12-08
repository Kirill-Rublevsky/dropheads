package io.github.kirillrublevsky.soulblade.effect;

import io.github.kirillrublevsky.soulblade.item.SoulbladeItemFactory;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

public final class HeldSoulEffectManager implements AutoCloseable {
    private final Plugin plugin;
    private final SoulbladeItemFactory items;
    private BukkitTask task;
    private int runeFrame;

    public HeldSoulEffectManager(Plugin plugin, SoulbladeItemFactory items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void start() {
        FileConfiguration config = plugin.getConfig();
        if (!config.getBoolean("effects.held-souls.enabled", true)) return;
        long interval = Math.max(2L, config.getLong("effects.held-souls.interval-ticks", 10L));
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, interval, interval);
    }

    private void tick() {
        FileConfiguration config = plugin.getConfig();
        long step = Math.max(1L, config.getLong("effects.held-souls.kills-per-particle", 25_000L));
        int maximum = Math.max(1, config.getInt("effects.held-souls.max-particles", 40));
        double viewDistance = Math.max(1.0, config.getDouble("effects.held-souls.view-distance-blocks", 32.0));

        for (Player holder : plugin.getServer().getOnlinePlayers()) {
            ItemStack held = holder.getInventory().getItemInMainHand();
            if (!items.isAuthenticBlade(held)) continue; // Fast path for every ordinary item.

            items.animateRunes(held, runeFrame);
            int amount = particleCount(items.cachedKills(held), step, maximum);
            Location origin = handLocation(holder);
            for (Player viewer : holder.getWorld().getNearbyPlayers(origin, viewDistance)) {
                viewer.spawnParticle(Particle.SOUL, origin, amount, 0.14, 0.20, 0.14, 0.012);
            }
        }
        runeFrame = (runeFrame + 1) % 7;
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
