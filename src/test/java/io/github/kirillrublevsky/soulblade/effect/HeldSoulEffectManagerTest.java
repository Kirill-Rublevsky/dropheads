package io.github.kirillrublevsky.soulblade.effect;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HeldSoulEffectManagerTest {
    @Test void particlesGrowWithKillsAndStayBounded() {
        assertEquals(1, HeldSoulEffectManager.particleCount(0, 25_000, 40));
        assertEquals(2, HeldSoulEffectManager.particleCount(25_000, 25_000, 40));
        assertEquals(21, HeldSoulEffectManager.particleCount(500_000, 25_000, 40));
        assertEquals(40, HeldSoulEffectManager.particleCount(1_000_000, 25_000, 40));
        assertEquals(40, HeldSoulEffectManager.particleCount(50_000_000, 25_000, 40));
    }
}
