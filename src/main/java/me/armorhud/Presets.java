package me.armorhud;

/** Три готовых набора настроек. */
public class Presets {
    public static final String[] NAMES = {"PvP", "Красиво", "Слабый ПК"};

    public static void apply(int preset) {
        preset = Math.floorMod(preset, NAMES.length);
        boolean pvp = preset == 0, pretty = preset == 1, weak = preset == 2;
        Bloom.enabled = pretty;
        Bloom.radius = 2;
        Bloom.intensity = 2;
        Bloom.threshold = 3;
        Glow.enabled = !weak;
        Glow.power = pretty ? 130 : 80;
        Glow.flow = pretty ? 1 : 0;
        SunsetSky.shimmer = pretty;
        SunsetSky.kind = pretty ? 2 : 0;
        Sky.preset = 0;
        Features.lowFire = pvp;
        Features.lowShield = pvp;
        Features.noHurtTilt = pvp;
        Cosmetics.weather = pretty ? 3 : 0;
        Ambient.circle = pretty;
        Ambient.cubes = false;
        SlashTrail.enabled = !weak;
        SwordTrail.enabled = pretty;
        Polish.liteMode = weak ? 1 : 2;
        Notifications.show(NAMES[preset], true);
    }
}
