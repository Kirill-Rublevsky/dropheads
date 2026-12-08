package io.github.kirillrublevsky.soulblade.item;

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

    public ExistingBladeRefreshListener(Plugin plugin, SoulbladeItemFactory items) {
        this.plugin = plugin;
        this.items = items;
    }

    public void refreshOnlinePlayers() {
        for (Player player : plugin.getServer().getOnlinePlayers()) refresh(player.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        // Run after inventory data has been fully attached to the player.
        Bukkit.getScheduler().runTask(plugin, () -> refresh(event.getPlayer().getInventory()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        refresh(event.getInventory());
        refresh(event.getPlayer().getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack item = event.getItem().getItemStack();
        if (item.getType() == org.bukkit.Material.NETHERITE_SWORD) items.refreshExisting(item);
    }

    private void refresh(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == org.bukkit.Material.NETHERITE_SWORD) items.refreshExisting(item);
        }
    }
}
