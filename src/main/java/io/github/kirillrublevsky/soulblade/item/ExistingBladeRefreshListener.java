package io.github.kirillrublevsky.soulblade.item;

import io.github.kirillrublevsky.soulblade.storage.SoulbladeStorage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Event-driven display migration for already existing signed blades. */
public final class ExistingBladeRefreshListener implements Listener {
    private final Plugin plugin;
    private final SoulbladeItemFactory items;
    private final SoulbladeStorage storage;

    public ExistingBladeRefreshListener(Plugin plugin, SoulbladeItemFactory items, SoulbladeStorage storage) {
        this.plugin = plugin;
        this.items = items;
        this.storage = storage;
    }

    public void refreshOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) refreshPlayer(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        // Run after inventory data has been fully attached to the player.
        Bukkit.getScheduler().runTask(plugin, () -> refreshPlayer(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        refresh(event.getInventory());
        if (event.getPlayer() instanceof Player player) refreshPlayer(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack item = event.getItem().getItemStack();
        if (item.getType() == org.bukkit.Material.NETHERITE_SWORD) {
            items.refreshExisting(item);
            if (event.getEntity() instanceof Player player) recordOwner(item, player);
        }
    }

    private void refreshPlayer(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) {
                items.refreshExisting(item); recordOwner(item, player);
            }
        }
    }

    private void recordOwner(ItemStack item, Player player) {
        items.bladeId(item).ifPresent(id -> storage.confirmOwner(id, player.getUniqueId(), player.getName())
            .exceptionally(error -> { plugin.getLogger().warning("Failed to record blade owner: " + error.getMessage()); return false; }));
    }

    private void refresh(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) items.refreshExisting(item);
        }
    }
}
