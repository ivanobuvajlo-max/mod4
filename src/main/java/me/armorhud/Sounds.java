package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/** Свои звуки удара и убийства. Слышны только тебе, берутся из самой игры. */
public class Sounds {
    public static final String[] NAMES = {"Выкл", "Опыт", "Колокол", "Пинг", "Аметист", "Удар: Щелчок", "Удар: Мягкий", "Удар: Дзынь", "Удар: Глухой", "Удар: Хруст", "Удар: Капля", "Удар: Клинок", "Удар: Дерево", "Удар: Пиксель", "Удар: Стекло", "Убийство: Победа", "Убийство: Колокол", "Убийство: Монета", "Убийство: Кристалл", "Убийство: Бас", "Убийство: Уровень", "Убийство: Взрыв", "Убийство: Аркада", "Убийство: Аккорд", "Убийство: Сталь", "Удар: Панч", "Удар: Сталь+", "Удар: Поп", "Удар: Тяжёлый", "Удар: Крит", "Убийство: Арфа", "Убийство: Гром", "Убийство: Триумф", "Убийство: Искры", "Убийство: Ретро"};
    public static int hit = 0;
    public static int kill = 0;
    public static int volume = 60; // %
    public static int pitch = 10;  // высота тона в десятых: 10 = обычная

    private static final int CRIT_LAYER = 29; // «Удар: Крит»

    /** Звук удара по типу: лёгкий разброс тона, слабый — тихий и глухой, крит — с наслоением. */
    static void playHit(int kind) {
        if (hit <= 0) {
            return;
        }
        float spread = 0.92f + (float) Math.random() * 0.16f;
        if (kind == HitSparks.WEAK) {
            play(hit, 0.35f, 0.82f * spread);
        } else if (kind == HitSparks.CRIT) {
            play(hit, 1f, 1.06f * spread);
            if (hit != CRIT_LAYER) {
                play(CRIT_LAYER, 0.7f, spread);
            }
        } else {
            play(hit, 0.9f, spread);
        }
    }

    public static void play(int choice) {
        play(choice, 1f, 1f);
    }

    private static void play(int choice, float gain, float tone) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (choice <= 0 || client.player == null) {
            return;
        }
        SoundEvent sound = switch (choice) {
            case 1 -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case 2 -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
            case 3 -> SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
            case 5 -> SoundEvent.of(Identifier.of("armorhud", "hit1"));
            case 6 -> SoundEvent.of(Identifier.of("armorhud", "hit2"));
            case 7 -> SoundEvent.of(Identifier.of("armorhud", "hit3"));
            case 8 -> SoundEvent.of(Identifier.of("armorhud", "hit4"));
            case 9 -> SoundEvent.of(Identifier.of("armorhud", "hit5"));
            case 10 -> SoundEvent.of(Identifier.of("armorhud", "hit6"));
            case 11 -> SoundEvent.of(Identifier.of("armorhud", "hit7"));
            case 12 -> SoundEvent.of(Identifier.of("armorhud", "hit8"));
            case 13 -> SoundEvent.of(Identifier.of("armorhud", "hit9"));
            case 14 -> SoundEvent.of(Identifier.of("armorhud", "hit10"));
            case 15 -> SoundEvent.of(Identifier.of("armorhud", "kill1"));
            case 16 -> SoundEvent.of(Identifier.of("armorhud", "kill2"));
            case 17 -> SoundEvent.of(Identifier.of("armorhud", "kill3"));
            case 18 -> SoundEvent.of(Identifier.of("armorhud", "kill4"));
            case 19 -> SoundEvent.of(Identifier.of("armorhud", "kill5"));
            case 20 -> SoundEvent.of(Identifier.of("armorhud", "kill6"));
            case 21 -> SoundEvent.of(Identifier.of("armorhud", "kill7"));
            case 22 -> SoundEvent.of(Identifier.of("armorhud", "kill8"));
            case 23 -> SoundEvent.of(Identifier.of("armorhud", "kill9"));
            case 24 -> SoundEvent.of(Identifier.of("armorhud", "kill10"));
            case 25 -> SoundEvent.of(Identifier.of("armorhud", "hit11"));
            case 26 -> SoundEvent.of(Identifier.of("armorhud", "hit12"));
            case 27 -> SoundEvent.of(Identifier.of("armorhud", "hit13"));
            case 28 -> SoundEvent.of(Identifier.of("armorhud", "hit14"));
            case 29 -> SoundEvent.of(Identifier.of("armorhud", "hit15"));
            case 30 -> SoundEvent.of(Identifier.of("armorhud", "kill11"));
            case 31 -> SoundEvent.of(Identifier.of("armorhud", "kill12"));
            case 32 -> SoundEvent.of(Identifier.of("armorhud", "kill13"));
            case 33 -> SoundEvent.of(Identifier.of("armorhud", "kill14"));
            case 34 -> SoundEvent.of(Identifier.of("armorhud", "kill15"));
            default -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
        };
        client.player.playSound(sound, volume / 100f * gain, pitch / 10f * tone);
    }
}
