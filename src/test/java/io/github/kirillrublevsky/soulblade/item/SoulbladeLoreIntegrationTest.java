package io.github.kirillrublevsky.soulblade.item;

import io.github.kirillrublevsky.soulblade.level.LevelingManager;
import io.github.kirillrublevsky.soulblade.security.ItemSigner;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SoulbladeLoreIntegrationTest {
    private SoulbladeItemFactory items;

    @BeforeEach void setUp() {
        MockBukkit.mock();
        items = new SoulbladeItemFactory("soulblade_test", new ItemSigner("integration-test-secret-that-is-long-enough"), new LevelingManager());
    }

    @AfterEach void tearDown() { MockBukkit.unmock(); }

    @Test void absorbedSoulsLoreUpdatesAcrossAllImportantBoundaries() {
        ItemStack blade = items.createBlade(UUID.randomUUID(), 0);
        assertLoreContains(blade, "Поглощено душ  0");

        items.update(blade, 1);
        assertLoreContains(blade, "Поглощено душ  1");

        items.update(blade, 416);
        assertLoreContains(blade, "Поглощено душ  416");

        items.update(blade, 1_000_000);
        assertLoreContains(blade, "Поглощено душ  1 000 000");

        items.update(blade, 1_000_001);
        assertLoreContains(blade, "Поглощено душ  1 000 001");
    }

    private void assertLoreContains(ItemStack blade, String expected) {
        String lore = blade.getItemMeta().lore().stream()
            .map(PlainTextComponentSerializer.plainText()::serialize)
            .reduce("", (left, right) -> left + "\n" + right)
            .replace('\u00A0', ' ');
        assertTrue(lore.contains(expected), () -> "Expected lore to contain '" + expected + "' but was:" + lore);
    }
}
