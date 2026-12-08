package io.github.kirillrublevsky.soulblade.api.event;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/** Fired on the main thread after a counted kill has been committed to storage. */
public final class SoulbladeKillEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();
    private final Player killer; private final LivingEntity victim; private final UUID bladeId;
    private final long totalKills; private final int level;
    public SoulbladeKillEvent(Player killer, LivingEntity victim, UUID bladeId, long totalKills, int level) {
        this.killer=killer;this.victim=victim;this.bladeId=bladeId;this.totalKills=totalKills;this.level=level;
    }
    public Player getKiller(){return killer;} public LivingEntity getVictim(){return victim;}
    public UUID getBladeId(){return bladeId;} public long getTotalKills(){return totalKills;} public int getLevel(){return level;}
    @Override public @NotNull HandlerList getHandlers(){return HANDLERS;}
    public static @NotNull HandlerList getHandlerList(){return HANDLERS;}
}
