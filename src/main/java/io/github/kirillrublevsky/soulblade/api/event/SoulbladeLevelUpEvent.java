package io.github.kirillrublevsky.soulblade.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Fired on the main thread after the new level and item lore are committed. */
public final class SoulbladeLevelUpEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player player; private final UUID bladeId; private final int previousLevel, newLevel; private final long totalKills;
    public SoulbladeLevelUpEvent(Player player,UUID bladeId,int previousLevel,int newLevel,long totalKills){this.player=player;this.bladeId=bladeId;this.previousLevel=previousLevel;this.newLevel=newLevel;this.totalKills=totalKills;}
    public Player getPlayer(){return player;} public UUID getBladeId(){return bladeId;} public int getPreviousLevel(){return previousLevel;} public int getNewLevel(){return newLevel;} public long getTotalKills(){return totalKills;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}
