package me.armorhud;

/** Настройки нового набора: комбо удара, хитбоксы, предметы. */
public final class Pvp {
    private Pvp() {
    }

    public static boolean itemPhysics = false;

    static void load(java.util.Properties p) {
        HitFx.bubble = Config.flag(p, "hit.bubble", HitFx.bubble);
        HitFx.punch = Config.whole(p, "hit.punch", HitFx.punch, 0, 3);
        JumpWave.runes = Config.flag(p, "jumpWave.runes", JumpWave.runes);
        Hitboxes.enabled = Config.flag(p, "hitbox.on", Hitboxes.enabled);
        Hitboxes.always = Config.flag(p, "hitbox.always", Hitboxes.always);
        Hitboxes.style = Config.whole(p, "hitbox.style", Hitboxes.style, 0, Hitboxes.STYLES.length - 1);
        Hitboxes.color = Config.whole(p, "hitbox.color", Hitboxes.color, 0, Hitboxes.COLORS.length - 1);
        Hitboxes.thickness = Config.whole(p, "hitbox.width", Hitboxes.thickness, 1, 5);
        itemPhysics = Config.flag(p, "item.physics", itemPhysics);
        SlotMarks.highlight = Config.flag(p, "item.highlight", SlotMarks.highlight);
        SlotMarks.seconds = Config.flag(p, "item.seconds", SlotMarks.seconds);
    }

    static void save(java.util.Properties p) {
        Config.put(p, "hit.bubble", HitFx.bubble);
        Config.put(p, "hit.punch", HitFx.punch);
        Config.put(p, "jumpWave.runes", JumpWave.runes);
        Config.put(p, "hitbox.on", Hitboxes.enabled);
        Config.put(p, "hitbox.always", Hitboxes.always);
        Config.put(p, "hitbox.style", Hitboxes.style);
        Config.put(p, "hitbox.color", Hitboxes.color);
        Config.put(p, "hitbox.width", Hitboxes.thickness);
        Config.put(p, "item.physics", itemPhysics);
        Config.put(p, "item.highlight", SlotMarks.highlight);
        Config.put(p, "item.seconds", SlotMarks.seconds);
    }
}
