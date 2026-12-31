package me.armorhud;

import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;

/** Раз в тик: следит за важными зельями и прочностью брони и показывает карточку один раз. */
final class Alerts {
    static boolean potions = true;
    static boolean armor = true;

    private static final int WARN_TICKS = 100;    // 5 секунд
    private static final long ARMOR_LIFE = 4000;  // мс

    private static final List<RegistryEntry<StatusEffect>> EFFECTS = List.of(
        StatusEffects.STRENGTH, StatusEffects.SPEED, StatusEffects.FIRE_RESISTANCE, StatusEffects.INVISIBILITY);
    private static final String[] EFFECT_KEYS = {"fx0", "fx1", "fx2", "fx3"};
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] ARMOR_KEYS = {"armor0", "armor1", "armor2", "armor3"};

    private static final boolean[] EFFECT_WARNED = new boolean[4];
    private static final Item[] ARMOR_WARNED = new Item[4];
    private static Object world;

    private Alerts() {
    }

    static void tick(MinecraftClient client) {
        if (!potions && !armor) {
            forget();
            return;
        }
        if (client.world == null || client.player == null || !client.player.isAlive()) {
            forget();
            return;
        }
        if (world != client.world) {
            forget();
            world = client.world;
        }
        for (int i = 0; i < EFFECT_KEYS.length; i++) {
            effect(client, i);
        }
        for (int i = 0; i < SLOTS.length; i++) {
            armor(client, i);
        }
    }

    private static void forget() {
        if (world == null) {
            return;
        }
        world = null;
        for (int i = 0; i < 4; i++) {
            EFFECT_WARNED[i] = false;
            ARMOR_WARNED[i] = null;
        }
        Notifications.clearAlerts();
    }

    private static void effect(MinecraftClient client, int i) {
        StatusEffectInstance effect = potions ? client.player.getStatusEffect(EFFECTS.get(i)) : null;
        if (effect == null || effect.isInfinite() || effect.getDuration() > WARN_TICKS) {
            // Эффект выпит заново, снят молоком или выключен: убираем карточку.
            // Если он просто дотикал до конца, карточка исчезнет сама.
            if (EFFECT_WARNED[i]) {
                EFFECT_WARNED[i] = false;
                Notifications.dismiss(EFFECT_KEYS[i]);
            }
            return;
        }
        if (EFFECT_WARNED[i] || effect.getDuration() <= 0) {
            return;
        }
        EFFECT_WARNED[i] = true;
        StatusEffect type = effect.getEffectType().value();
        Notifications.alert(EFFECT_KEYS[i], type.getName().getString(),
            Lang.russian ? "Заканчивается!" : "Running out!", null,
            0xFF000000 | type.getColor(), effect.getDuration() * 50L);
    }

    private static void armor(MinecraftClient client, int i) {
        ItemStack stack = client.player.getEquippedStack(SLOTS[i]);
        if (!armor || stack.isEmpty() || !stack.isDamageable()) {
            disarm(i);
            return;
        }
        int max = stack.getMaxDamage();
        int left = max - stack.getDamage();
        if (ARMOR_WARNED[i] != null && ARMOR_WARNED[i] != stack.getItem()) {
            disarm(i);
        }
        if (left * 4 >= max) {
            disarm(i); // выше 25%: починили (запас, чтобы Починка не дёргала карточку)
        } else if (left * 5 < max && ARMOR_WARNED[i] == null) {
            ARMOR_WARNED[i] = stack.getItem();
            Notifications.alert(ARMOR_KEYS[i], stack.getName().getString(),
                (Lang.russian ? "Прочность " : "Durability ") + Math.max(1, left * 100 / max) + "%",
                stack.copy(), 0xFFFF5A6E, ARMOR_LIFE);
        }
    }

    private static void disarm(int i) {
        if (ARMOR_WARNED[i] != null) {
            ARMOR_WARNED[i] = null;
            Notifications.dismiss(ARMOR_KEYS[i]);
        }
    }
}
