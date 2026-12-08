package io.github.kirillrublevsky.soulblade.item;

import io.github.kirillrublevsky.soulblade.combat.CombatManager;
import io.github.kirillrublevsky.soulblade.head.MobHeadRegistry;
import io.github.kirillrublevsky.soulblade.level.LevelingManager;
import io.github.kirillrublevsky.soulblade.security.ItemSigner;
import io.github.kirillrublevsky.soulblade.storage.SoulbladeStorage;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CombatManagerIntegrationTest {
    private Plugin plugin;
    private SoulbladeItemFactory items;

    @BeforeEach void setUp() {
        MockBukkit.mock();
        plugin = mock(Plugin.class);
        when(plugin.getConfig()).thenReturn(new YamlConfiguration());
        items = new SoulbladeItemFactory("soulblade_combat_test", new ItemSigner("combat-test-secret-that-is-long-enough"), new LevelingManager());
    }

    @AfterEach void tearDown() { MockBukkit.unmock(); }

    @Test void creditsTheAuthenticBladeHeldInMainHandWhenVictimDies() {
        UUID bladeId = UUID.randomUUID();
        ItemStack blade = items.createBlade(bladeId, 0);
        Player killer = MockBukkit.getMock().addPlayer();
        killer.getInventory().setItemInMainHand(blade);

        LivingEntity victim = mock(LivingEntity.class);
        when(victim.getKiller()).thenReturn(killer);
        UUID victimId = UUID.randomUUID();
        when(victim.getUniqueId()).thenReturn(victimId);

        EntityDeathEvent death = mock(EntityDeathEvent.class);
        when(death.getEntity()).thenReturn(victim);
        when(death.getEntityType()).thenReturn(EntityType.ZOMBIE);

        SoulbladeStorage storage = mock(SoulbladeStorage.class);
        when(storage.countKill(any(), any(), any(), anyString(), anyBoolean(), anyLong(), anyBoolean()))
            .thenReturn(new CompletableFuture<>());

        CombatManager combat = new CombatManager(plugin, items, storage, new LevelingManager(), mock(MobHeadRegistry.class));
        combat.death(death);

        ArgumentCaptor<UUID> creditedBlade = ArgumentCaptor.forClass(UUID.class);
        verify(storage).countKill(any(), creditedBlade.capture(), eq(victimId), eq("ZOMBIE"), eq(false), anyLong(), eq(false));
        assertEquals(bladeId, creditedBlade.getValue());
    }

    @Test void doesNotCreditABladeThatIsOnlyInTheOffHand() {
        Player killer = MockBukkit.getMock().addPlayer();
        killer.getInventory().setItemInOffHand(items.createBlade(UUID.randomUUID(), 0));

        LivingEntity victim = mock(LivingEntity.class);
        when(victim.getKiller()).thenReturn(killer);

        EntityDeathEvent death = mock(EntityDeathEvent.class);
        when(death.getEntity()).thenReturn(victim);

        SoulbladeStorage storage = mock(SoulbladeStorage.class);
        new CombatManager(plugin, items, storage, new LevelingManager(), mock(MobHeadRegistry.class)).death(death);

        verifyNoInteractions(storage);
    }
}
