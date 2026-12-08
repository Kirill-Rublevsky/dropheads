package io.github.kirillrublevsky.soulblade.item;

import io.github.kirillrublevsky.soulblade.level.BladeTitles;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SoulbladeTitleTest {
    @Test void titlesFollowKillMilestones() {
        assertEquals("Спящий клинок", BladeTitles.title(0));
        assertEquals("Пробуждённый", BladeTitles.title(10_000));
        assertEquals("Пожиратель душ", BladeTitles.title(100_000));
        assertEquals("Вестник смерти", BladeTitles.title(500_000));
        assertEquals("Легенда OVENQUILL", BladeTitles.title(1_000_000));
        assertEquals("Легенда OVENQUILL", BladeTitles.title(50_000_000));
    }
}
