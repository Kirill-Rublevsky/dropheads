package io.github.kirillrublevsky.soulblade.api.event;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Fired before a bonus head is dropped. Other plugins may cancel or replace the head. */
public final class SoulbladeHeadDropEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player killer; private final LivingEntity victim; private final UUID bladeId;
    private ItemStack head; private boolean cancelled;
    public SoulbladeHeadDropEvent(Player killer,LivingEntity victim,UUID bladeId,ItemStack head){this.killer=killer;this.victim=victim;this.bladeId=bladeId;this.head=head;}
    public Player getKiller(){return killer;} public LivingEntity getVictim(){return victim;} public UUID getBladeId(){return bladeId;}
    public ItemStack getHead(){return head;} public void setHead(ItemStack head){this.head=head;}
    @Override public boolean isCancelled(){return cancelled;} @Override public void setCancelled(boolean cancelled){this.cancelled=cancelled;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}
