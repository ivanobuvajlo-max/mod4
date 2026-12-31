package me.armorhud;

/** Три готовых набора настроек. */
public class Presets {
    private static final int HOTBAR_GLASS = 2; // «Стекло» в HotbarArt.NAMES
    public static final String[] NAMES = {"PvP / Дуэли", "Эстетик", "Слабый ПК", "Max FPS"};

    public static void apply(int preset) {
        preset = Math.floorMod(preset, NAMES.length);
        boolean pvp = preset == 0, pretty = preset == 1, weak = preset == 2;
        Bloom.enabled = pretty;
        Bloom.radius = 2;
        Bloom.intensity = 1;
        Bloom.threshold = 80;
        Glow.enabled = !weak;
        Glow.power = pretty ? 85 : 70;
        BloomFx.strength = 70;
        Glow.flow = pretty ? 1 : 0;
        SunsetSky.shimmer = pretty;
        if (!pretty) {
            hideSky();
        }
        Sky.preset = 0;
        Features.lowFire = pvp;
        Features.lowShield = pvp;
        Features.noHurtTilt = pvp;
        TimeChanger.mode = 0;
        Watermark.compact = false;
        Ambience.mode = 0; // «Эстетик» включит своё ниже
        Ambience.tilt = 0;
        Cosmetics.weather = pretty ? 3 : 0;
        Ambient.circle = pretty;
        Ambient.cubes = false;
        SlashTrail.enabled = !weak;
        SwordTrail.enabled = pretty;
        Polish.liteMode = weak ? 1 : 2;
        HitSparks.amount = 12;
        if (weak) {
            Reflections.mode = 0; // раньше их глушил лёгкий режим
            Fog.dust = false;     // пылинки и туман «Эстетика» слабому ПК не нужны
            Fog.sync = false;
            // Остатки «Эстетика», которые раньше переживали смену пресета.
            Fog.preset = 0;
            DeepSky.enabled = false;
            Aurora.enabled = false;
            LightDust.enabled = false;
            JumpWave.enabled = false;
            BloomFx.enabled = false;
            ParticleGlow.enabled = false;
            HandGlow.enabled = false;
            PlayerGlow.mode = 0;
            Effects.aura = false;
            Liquid.enabled = false;
        }
        if (preset == 3) {
            // Max FPS: самое лёгкое, что остаётся в моде.
            Bloom.enabled = false;  // постобработка из нескольких проходов
            Reflections.mode = 0;   // отражения выключены: самый тяжёлый проход (56 шагов на пиксель)
            Liquid.enabled = false; // стекло с размытием тоже выключено
            Glow.enabled = false;
            Decor.materialMode = 0; // блик и контур считаются на CPU по вершинам
            Decor.trail = false;    // след декора в Max FPS не нужен
            SunsetSky.shimmer = false;
            hideSky();
            Cosmetics.weather = 0;
            Ambient.circle = false;
            Ambient.cubes = false;
            SlashTrail.enabled = false;
            SwordTrail.enabled = false;
            Polish.liteMode = 1;
            MotionBlur.enabled = false;
            DeepSky.enabled = false;
            LightDust.enabled = false;
            JumpWave.enabled = false;
            HitSparks.amount = 6;
        }
        if (pvp) {
            duel();
        } else if (pretty) {
            aesthetic();
        }
        Notifications.show(NAMES[preset], true);
    }

    private static void hideSky() {
        if (!SunsetSky.selected.isEmpty()) {
            SunsetSky.remembered = SunsetSky.selected;
        }
        SunsetSky.selected = "";
    }

    /** Максимум FPS и чистый обзор; Target ESP и нужные блоки HUD остаются. */
    private static void duel() {
        Bloom.enabled = false;
        BloomFx.enabled = false;
        Glow.enabled = false;
        ParticleGlow.enabled = false;
        HandGlow.enabled = false;
        PlayerGlow.mode = 0;
        Reflections.mode = 0;
        Liquid.enabled = false; // стекло хотбара остаётся, но без размытия
        MotionBlur.enabled = false;
        DeepSky.enabled = false;
        Aurora.enabled = false;
        LightDust.enabled = false;
        Fog.preset = 0;
        Fog.sync = false;
        Fog.dust = false;
        Ambient.circle = false;
        Effects.aura = false;
        SwordTrail.enabled = false;
        SlashTrail.enabled = false;
        Trail.style = 0;
        JumpWave.enabled = false;
        HitSparks.amount = 6;
        HitSparks.stars = false;
        Polish.liteMode = 1;
        // Производительность: умный буст мобов, без погоды, частиц порталов и бликов.
        EntityBoost.enabled = true;
        EntityBoost.noShadows = true;
        RenderBoost.blockEntities = true;
        RenderBoost.noGlint = true;
        RenderBoost.noParticles = true;
        RenderBoost.simpleFire = true;
        TargetMarker.enabled = true;
        TargetMarker.style = 0;
        TargetMarker.thickness = 2;
        TargetMarker.size = 90;
        Hotbar.style = HOTBAR_GLASS;
        Hotbar.color = 0;
        Style.scale = 85;
        Watermark.enabled = true;
        Watermark.compact = true;
        Features.keystrokes = true;
        Session.enabled = false;
        Polish.compass = false;
    }

    /** Закатное небо, двойные круги, градиентный шлейф, пылинки, мягкий Bloom и тёмное стекло. */
    private static void aesthetic() {
        Ultra.enabled = false;
        // Тонировка мира под небо и лёгкий крен камеры.
        Ambience.mode = 1;
        Ambience.level = 2;
        Ambience.tilt = 1;
        Ambience.screenBlur = true;
        // Небо: выбранный вами пресет остаётся, иначе «Розовый закат».
        SunsetSky.scan();
        if (Sky.preset == 0) {
            Sky.preset = 8; // «Розовый закат»
        }
        DeepSky.enabled = true; // под панорамой не рисуется, нужен для цветного неба
        Aurora.enabled = false;
        TimeChanger.mode = TimeChanger.SUNSET;
        Fog.preset = 3;
        Fog.sync = true; // «Туман под цвет неба»
        Fog.start = 32;
        Fog.end = 160;
        // Пылинки.
        LightDust.enabled = true;
        LightDust.style = 0;
        LightDust.amount = 90;
        Fog.dust = true;
        Fog.dustType = 1; // светлячки
        Fog.dustAmount = 3;
        // Мягкое свечение.
        Bloom.enabled = true;
        BloomFx.enabled = true;
        BloomFx.strength = 60;
        ParticleGlow.enabled = true;
        // Прыжок и шлейф.
        JumpWave.enabled = true;
        JumpWave.style = 0; // Double Neon
        JumpWave.themeColor = true;
        Trail.style = 1; // лента
        Trail.color = 3; // градиент
        Trail.hue = 310;
        Trail.hue2 = 30;
        Trail.length = 1200;
        HitSparks.stars = true;
        // Стекло.
        Liquid.enabled = true;
        MenuStyle.current = 0; // Dark Glass
        Hotbar.style = HOTBAR_GLASS;
        Hotbar.color = 0;
        GlassBars.enabled = true;
        // Снять ускорители, оставшиеся после PvP-пресета.
        EntityBoost.enabled = false;
        SpawnBoost.enabled = false;
        WorldBoost.enabled = false;
        RenderBoost.blockEntities = false;
        RenderBoost.noGlint = false;
        RenderBoost.noParticles = false;
        RenderBoost.simpleFire = false;
        Polish.liteMode = 0;
        Style.scale = 100;
        Watermark.enabled = true;
        // То, что менял PvP-пресет.
        HandGlow.enabled = true;
        Features.keystrokes = false;
        TargetMarker.thickness = 2;
        TargetMarker.size = 100;
        // Баланс свечения: светятся только самые яркие места, ореол умеренный.
        Bloom.radius = 2;
        Bloom.intensity = 1;
        Bloom.threshold = 85;
        EffectBloom.isolated = true;
        EffectBloom.intensity = 2;
        EffectBloom.spread = 2;
        BloomFx.strength = 50;
        HitFx.bubble = true;
        HitFx.punch = 1;
        JumpWave.runes = true;
        Ambience.smoothView = true;
    }
}
