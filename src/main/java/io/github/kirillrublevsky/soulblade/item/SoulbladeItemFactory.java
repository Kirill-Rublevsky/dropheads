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

import java.util.List;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Function;

public final class SoulbladeItemFactory {
    public static final int DATA_VERSION = 1;
    private final NamespacedKey typeKey, idKey, versionKey, signatureKey, cachedKillsKey;
    private final NamespacedKey damageModifierKey;
    private final ItemSigner signer;
    private final LevelingManager leveling;

    public SoulbladeItemFactory(Plugin plugin, ItemSigner signer, LevelingManager leveling) {
        this(key -> new NamespacedKey(plugin, key), signer, leveling);
    }

    SoulbladeItemFactory(String namespace, ItemSigner signer, LevelingManager leveling) {
        this(key -> new NamespacedKey(namespace, key), signer, leveling);
    }

    private SoulbladeItemFactory(Function<String, NamespacedKey> keys, ItemSigner signer, LevelingManager leveling) {
        this.signer = signer;
        this.leveling = leveling;
        typeKey = keys.apply("item_type");
        idKey = keys.apply("blade_uuid");
        versionKey = keys.apply("data_version");
        signatureKey = keys.apply("signature");
        cachedKillsKey = keys.apply("cached_kills");
        damageModifierKey = keys.apply("soulblade_damage");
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
        applyDisplay(meta, kills);
        item.setItemMeta(meta);
        return item;
    }

    public void update(ItemStack item, long kills) {
        if (!isAuthenticBlade(item)) return;
        ItemMeta meta = item.getItemMeta();
        meta.setUnbreakable(true);
        for (var enchantment : List.copyOf(meta.getEnchants().keySet())) meta.removeEnchant(enchantment);
        meta.getPersistentDataContainer().set(cachedKillsKey, PersistentDataType.LONG, Math.max(0, kills));
        applyDisplay(meta, kills);
        item.setItemMeta(meta);
    }

    private void applyDisplay(ItemMeta meta, long kills) {
        int level = leveling.level(kills);
        meta.displayName(line("✦ Клинок душ", 0xA8E6CF));
        var lore = new java.util.ArrayList<Component>();
        lore.add(Component.empty());
        lore.add(line("✦  ЛЕГЕНДАРНЫЙ АРТЕФАКТ  ✦", 0xC8A2FF));
        lore.add(line("Души павших пробуждают его силу.", 0x789E90));
        lore.add(Component.empty());
        lore.add(line("Уровень  ", 0x789E90).append(line(level + "/50", 0xF5F5F5)));
        lore.add(line("Титул  ", 0x789E90).append(line(BladeTitles.title(kills), titleColor(kills))));
        lore.add(line("Поглощено душ  ", 0x789E90).append(line(NumberFormat.getIntegerInstance(Locale.forLanguageTag("ru-RU")).format(kills), 0xA8E6CF)));
        lore.add(Component.empty());
        lore.add(line("⟦ ", 0x315C4B)
            .append(Component.text("SOULBOUND", TextColor.color(0xC8A2FF))
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.OBFUSCATED, true))
            .append(line(" ⟧", 0x315C4B)));
        lore.add(Component.empty());
        lore.add(line("Урон  ", 0x789E90).append(line("0.5 HP", 0xF5F5F5))
            .append(line("   •   Прочность  ", 0x557A6B)).append(line("∞", 0xA8E6CF)));
        lore.add(line("Клинок отвергает любые зачарования.", 0x557A6B));
        if (level == 50) lore.add(line("✦ Душа клинка пробуждена полностью ✦", 0xC8A2FF));
        meta.lore(lore);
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

    public boolean refreshExisting(ItemStack item) {
        OptionalLong kills = cachedKillsIfAuthentic(item);
        if (kills.isEmpty()) return false;
        update(item, kills.getAsLong());
        return true;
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
        return cachedKillsIfAuthentic(item).orElse(0);
    }

    public OptionalLong cachedKillsIfAuthentic(ItemStack item) {
        if (!isAuthenticBlade(item)) return OptionalLong.empty();
        Long value = item.getItemMeta().getPersistentDataContainer().get(cachedKillsKey, PersistentDataType.LONG);
        return OptionalLong.of(value == null ? 0 : Math.max(0, value));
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
