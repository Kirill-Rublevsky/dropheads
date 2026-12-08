package io.github.kirillrublevsky.soulblade.level;

public final class BladeTitles {
    private BladeTitles() {}
    public static String title(long kills) {
        if (kills >= 1_000_000L) return "Легенда OVENQUILL";
        if (kills >= 500_000L) return "Вестник смерти";
        if (kills >= 100_000L) return "Пожиратель душ";
        if (kills >= 10_000L) return "Пробуждённый";
        return "Спящий клинок";
    }
}
