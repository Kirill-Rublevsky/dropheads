package io.github.kirillrublevsky.soulblade.api;

import io.github.kirillrublevsky.soulblade.item.SoulbladeItemFactory;
import io.github.kirillrublevsky.soulblade.level.LevelingManager;
import io.github.kirillrublevsky.soulblade.level.BladeTitles;
import io.github.kirillrublevsky.soulblade.storage.SoulbladeStorage;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public final class SoulbladeApiImpl implements SoulbladeApi {
    private final SoulbladeItemFactory items;
    private final LevelingManager leveling;
    private final SoulbladeStorage storage;

    public SoulbladeApiImpl(SoulbladeItemFactory items, LevelingManager leveling, SoulbladeStorage storage) {
        this.items = items; this.leveling = leveling; this.storage = storage;
    }
    @Override public boolean isSoulblade(ItemStack item) { return items.isAuthenticBlade(item); }
    @Override public Optional<UUID> getBladeId(ItemStack item) { return items.bladeId(item); }
    @Override public long getCachedKills(ItemStack item) { return items.cachedKills(item); }
    @Override public int getLevel(long kills) { return leveling.level(kills); }
    @Override public String getTitle(long kills) { return BladeTitles.title(kills); }
    @Override public CompletableFuture<Optional<SoulbladeSnapshot>> getBlade(UUID id) {
        return storage.get(id).thenApply(value -> value.map(data -> new SoulbladeSnapshot(data.id(), data.kills(),
            leveling.level(data.kills()), data.revision(), data.creator(), data.creatorName(), data.createdAt(), data.status())));
    }
}
