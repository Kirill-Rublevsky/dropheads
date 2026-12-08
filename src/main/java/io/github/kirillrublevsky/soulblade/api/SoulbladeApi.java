package io.github.kirillrublevsky.soulblade.api;

import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Public API obtainable through Bukkit's ServicesManager. All database reads are asynchronous. */
public interface SoulbladeApi {
    boolean isSoulblade(ItemStack item);
    Optional<UUID> getBladeId(ItemStack item);
    long getCachedKills(ItemStack item);
    int getLevel(long kills);
    String getTitle(long kills);
    CompletableFuture<Optional<SoulbladeSnapshot>> getBlade(UUID bladeId);
}
