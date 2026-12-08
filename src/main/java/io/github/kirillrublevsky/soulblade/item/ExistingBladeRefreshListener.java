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
import org.bukkit.event.player.PlayerItemHeldEvent;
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
    public void onHeld(PlayerItemHeldEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            int slot = event.getNewSlot();
            ItemStack item = event.getPlayer().getInventory().getItem(slot);
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) {
                items.refreshExisting(item); syncFromStorage(event.getPlayer().getInventory(), slot);
            }
        });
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
            if (event.getEntity() instanceof Player player) {
                recordOwner(item, player);
                Bukkit.getScheduler().runTask(plugin, () -> refreshPlayer(player));
            }
        }
    }

    private void refreshPlayer(Player player) {
        ItemStack[] contents = player.getInventory().getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) {
                items.refreshExisting(item); recordOwner(item, player); syncFromStorage(player.getInventory(), slot);
            }
        }
    }

    private void recordOwner(ItemStack item, Player player) {
        items.bladeId(item).ifPresent(id -> storage.confirmOwner(id, player.getUniqueId(), player.getName())
            .exceptionally(error -> { plugin.getLogger().warning("Failed to record blade owner: " + error.getMessage()); return false; }));
    }

    private void refresh(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) {
                items.refreshExisting(item); syncFromStorage(inventory, slot);
            }
        }
    }

    private void syncFromStorage(Inventory inventory, int slot) {
        ItemStack initial = inventory.getItem(slot);
        var id = items.bladeId(initial);
        if (id.isEmpty()) return;
        storage.get(id.get()).whenComplete((data, error) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (error != null) { plugin.getLogger().warning("Failed to synchronize blade lore: " + error.getMessage()); return; }
            if (data.isEmpty() || !"ACTIVE".equals(data.get().status())) return;
            ItemStack current = inventory.getItem(slot);
            if (items.bladeId(current).filter(id.get()::equals).isEmpty()) return;
            items.update(current, data.get().kills());
            inventory.setItem(slot, current);
        }));
    }
}
