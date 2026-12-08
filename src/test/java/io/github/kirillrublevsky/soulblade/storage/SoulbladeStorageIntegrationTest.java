package io.github.kirillrublevsky.soulblade.storage;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SoulbladeStorageIntegrationTest {
    @TempDir Path directory;

    @Test void killsCommitExactlyOnceAndContinuePastMillion() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("storage.type", "SQLITE");
        config.set("storage.sqlite-file", "integration.db");
        config.set("storage.queue-capacity", 128);
        config.set("plugin.server-id", "test");
        Plugin plugin = mock(Plugin.class);
        when(plugin.getConfig()).thenReturn(config);
        when(plugin.getDataFolder()).thenReturn(directory.toFile());

        UUID blade = UUID.randomUUID();
        UUID owner = UUID.randomUUID();
        UUID victim = UUID.randomUUID();
        UUID firstEvent = UUID.randomUUID();
        try (SoulbladeStorage storage = new SoulbladeStorage(plugin)) {
            assertEquals(0, storage.create(blade, owner, "Tester").join().kills());

            SoulbladeStorage.KillResult first = storage.countKill(firstEvent, blade, victim, "ZOMBIE", false, 0, false).join();
            assertTrue(first.counted());
            assertEquals(1, first.blade().kills());

            SoulbladeStorage.KillResult duplicate = storage.countKill(firstEvent, blade, victim, "ZOMBIE", false, 0, false).join();
            assertTrue(duplicate.duplicateEvent());
            assertEquals(1, duplicate.blade().kills());

            assertEquals(1_000_000, storage.setKills(blade, 1_000_000).join().kills());
            SoulbladeStorage.KillResult beyondMaximum = storage.countKill(UUID.randomUUID(), blade, victim, "ZOMBIE", false, 0, false).join();
            assertTrue(beyondMaximum.counted());
            assertEquals(1_000_001, beyondMaximum.blade().kills());

            SoulbladeStorage.KillResult firstPlayerKill = storage.countKill(UUID.randomUUID(), blade, victim, "PLAYER", true, 1_800_000, false).join();
            assertTrue(firstPlayerKill.counted());
            assertEquals(1_000_002, firstPlayerKill.blade().kills());

            SoulbladeStorage.KillResult repeatedPlayerKill = storage.countKill(UUID.randomUUID(), blade, victim, "PLAYER", true, 1_800_000, false).join();
            assertFalse(repeatedPlayerKill.counted());
            assertEquals("pvp-cooldown", repeatedPlayerKill.reason());
            assertEquals(1_000_002, repeatedPlayerKill.blade().kills());
        }
    }
}
