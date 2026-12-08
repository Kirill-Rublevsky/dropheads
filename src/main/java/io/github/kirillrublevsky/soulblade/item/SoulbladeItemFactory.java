package io.github.kirillrublevsky.soulblade.item;

import io.github.kirillrublevsky.soulblade.level.LevelingManager;
import io.github.kirillrublevsky.soulblade.level.BladeTitles;
import io.github.kirillrublevsky.soulblade.security.ItemSigner;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class SoulbladeItemFactory {
    public static final int DATA_VERSION = 1;
    private static final String[] RUNES = {"✦", "◈", "❖", "✧", "◇", "✺", "✶"};
    private static final int[] RUNE_COLORS = {0xA8E6CF, 0xB7DBE4, 0xC8A2FF, 0xE6B8FF, 0xF5F5F5, 0xC8A2FF, 0xA8E6CF};
    private final NamespacedKey typeKey, idKey, versionKey, signatureKey, cachedKillsKey;
    private final NamespacedKey damageModifierKey;
    private final ItemSigner signer;
    private final LevelingManager leveling;

    public SoulbladeItemFactory(Plugin plugin, ItemSigner signer, LevelingManager leveling) {
        this.signer = signer;
        this.leveling = leveling;
        typeKey = new NamespacedKey(plugin, "item_type");
        idKey = new NamespacedKey(plugin, "blade_uuid");
        versionKey = new NamespacedKey(plugin, "data_version");
        signatureKey = new NamespacedKey(plugin, "signature");
        cachedKillsKey = new NamespacedKey(plugin, "cached_kills");
        damageModifierKey = new NamespacedKey(plugin, "soulblade_damage");
    }

    public ItemStack createHeart() {
        UUID id = UUID.randomUUID();
        ItemStack item = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text("✦ Сердце душ", TextColor.color(0xC8A2FF)));
        writeIdentity(meta.getPersistentDataContainer(), "SOUL_HEART", id);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createBlade(UUID id, long kills) {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = item.getItemMeta();
        writeIdentity(meta.getPersistentDataContainer(), "SOULBLADE", id);
        meta.getPersistentDataContainer().set(cachedKillsKey, PersistentDataType.LONG, Math.max(0, kills));
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS);
        meta.removeAttributeModifier(Attribute.ATTACK_DAMAGE);
        meta.addAttributeModifier(Attribute.ATTACK_DAMAGE,
            new AttributeModifier(damageModifierKey, -0.5, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        applyDisplay(meta, kills, 0);
        item.setItemMeta(meta);
        return item;
    }

    public void update(ItemStack item, long kills) {
        if (!isAuthenticBlade(item)) return;
        ItemMeta meta = item.getItemMeta();
        meta.setUnbreakable(true);
        for (var enchantment : List.copyOf(meta.getEnchants().keySet())) meta.removeEnchant(enchantment);
        meta.getPersistentDataContainer().set(cachedKillsKey, PersistentDataType.LONG, Math.max(0, kills));
        applyDisplay(meta, kills, 0);
        item.setItemMeta(meta);
    }

    public void animateRunes(ItemStack item, int frame) {
        if (!isAuthenticBlade(item)) return;
        ItemMeta meta = item.getItemMeta();
        applyDisplay(meta, cachedKills(item), frame);
        item.setItemMeta(meta);
    }

    private void applyDisplay(ItemMeta meta, long kills, int frame) {
        int level = leveling.level(kills);
        NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU"));
        meta.displayName(line("✦ Клинок душ", 0xA8E6CF));
        var lore = new java.util.ArrayList<Component>();
        lore.add(Component.empty());
        lore.add(line("✦  ЛЕГЕНДАРНЫЙ АРТЕФАКТ  ✦", 0xC8A2FF));
        lore.add(line("Души павших пробуждают его силу.", 0x789E90));
        lore.add(Component.empty());
        lore.add(line("Уровень  ", 0x8A8A8A).append(line(level + "/50", 0xF5F5F5)));
        lore.add(line("Титул  ", 0x8A8A8A).append(line(BladeTitles.title(kills), titleColor(kills))));
        lore.add(line("Поглощено душ  ", 0x8A8A8A).append(line(numbers.format(kills), 0xA8E6CF)));
        lore.add(Component.empty());
        lore.add(animatedRunes(frame));
        lore.add(Component.empty());
        lore.add(line("Урон  ", 0x8A8A8A).append(line("0.5 HP", 0xF5F5F5))
            .append(line("   •   Прочность  ", 0x5F756D)).append(line("∞", 0xA8E6CF)));
        lore.add(line("Клинок отвергает любые зачарования.", 0x557A6B));
        if (level == 50) lore.add(line("✦ Душа клинка пробуждена полностью ✦", 0xC8A2FF));
        meta.lore(lore);
    }

    private Component animatedRunes(int frame) {
        Component result = Component.empty();
        int offset = Math.floorMod(frame, RUNES.length);
        for (int i = 0; i < RUNES.length; i++) {
            int index = (i + offset) % RUNES.length;
            if (i > 0) result = result.append(line("  ", 0x315C4B));
            result = result.append(line(RUNES[index], RUNE_COLORS[(i + frame) % RUNE_COLORS.length]));
        }
        return result.decoration(TextDecoration.ITALIC, false);
    }

    private Component line(String text, int color) {
        return Component.text(text, TextColor.color(color)).decoration(TextDecoration.ITALIC, false);
    }

    private int titleColor(long kills) {
        if (kills >= 1_000_000L) return 0xE6B8FF;
        if (kills >= 500_000L) return 0xC8A2FF;
        if (kills >= 100_000L) return 0xA8E6CF;
        if (kills >= 10_000L) return 0xB7DBE4;
        return 0x789E90;
    }

    private void writeIdentity(PersistentDataContainer pdc, String type, UUID id) {
        pdc.set(typeKey, PersistentDataType.STRING, type);
        pdc.set(idKey, PersistentDataType.STRING, id.toString());
        pdc.set(versionKey, PersistentDataType.INTEGER, DATA_VERSION);
        pdc.set(signatureKey, PersistentDataType.STRING, signer.sign(type, id, DATA_VERSION));
    }

    public boolean isAuthenticHeart(ItemStack item) { return validate(item, "SOUL_HEART").isPresent(); }
    public boolean isAuthenticBlade(ItemStack item) { return validate(item, "SOULBLADE").isPresent(); }
    public Optional<UUID> bladeId(ItemStack item) { return validate(item, "SOULBLADE"); }

    /** Display-only cache. The database remains authoritative for gameplay progress. */
    public long cachedKills(ItemStack item) {
        if (!isAuthenticBlade(item)) return 0;
        Long value = item.getItemMeta().getPersistentDataContainer().get(cachedKillsKey, PersistentDataType.LONG);
        return value == null ? 0 : Math.max(0, value);
    }

    private Optional<UUID> validate(ItemStack item, String expectedType) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String type = pdc.get(typeKey, PersistentDataType.STRING);
        String rawId = pdc.get(idKey, PersistentDataType.STRING);
        Integer version = pdc.get(versionKey, PersistentDataType.INTEGER);
        String signature = pdc.get(signatureKey, PersistentDataType.STRING);
        if (!expectedType.equals(type) || rawId == null || version == null) return Optional.empty();
        try {
            UUID id = UUID.fromString(rawId);
            return signer.verify(type, id, version, signature) ? Optional.of(id) : Optional.empty();
        } catch (IllegalArgumentException ignored) { return Optional.empty(); }
    }
}
