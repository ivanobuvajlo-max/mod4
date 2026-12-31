package me.armorhud;

import java.util.Properties;

/** Сохранение новых систем: Bloom частиц, шлейфы снарядов, звуки интерфейса, плеер. */
final class ConfigExtras {
    private ConfigExtras() {
    }

    static void load(Properties p, boolean startup) {
        ParticleGlow.enabled = Config.flag(p, "particleGlow", ParticleGlow.enabled);
        ParticleGlow.intensity = Config.whole(p, "particleGlowIntensity", ParticleGlow.intensity, 40, 200);
        ParticleGlow.radius = Config.whole(p, "particleGlowRadius", ParticleGlow.radius, 1, 5);
        ProjectileTrail.arrows = Config.flag(p, "trailArrows", ProjectileTrail.arrows);
        ProjectileTrail.pearls = Config.flag(p, "trailPearls", ProjectileTrail.pearls);
        ProjectileTrail.width = Config.whole(p, "trailProjectileWidth", ProjectileTrail.width, 50, 200);
        UiSounds.enabled = Config.flag(p, "uiSounds", UiSounds.enabled);
        UiSounds.volume = Config.whole(p, "uiSoundsVolume", UiSounds.volume, 10, 100);
        Music.repeat = Config.flag(p, "music.repeat", Music.repeat);
        Music.hudEnabled = Config.flag(p, "music.hud", Music.hudEnabled);
        Music.hudScale = Config.whole(p, "music.hudScale", Music.hudScale, 70, 150);
        BloomFx.enabled = Config.flag(p, "bloomFx", BloomFx.enabled);
        BloomFx.strength = Config.whole(p, "bloomFxStrength", BloomFx.strength, 20, 250);
        BloomFx.nightBoost = Config.flag(p, "bloomFxNight", BloomFx.nightBoost);
        FreeLook.enabled = Config.flag(p, "freeLook", FreeLook.enabled);
        FreeLook.toggleMode = Config.flag(p, "freeLookToggle", FreeLook.toggleMode);
        MiniPlayer.x = Config.whole(p, "music.miniX", MiniPlayer.x, 0, 100);
        MiniPlayer.y = Config.whole(p, "music.miniY", MiniPlayer.y, 0, 100);
        Decor.companion = Config.whole(p, "decor.companion", Decor.companion, 0, Decor.COMPANIONS.length - 1);
        Decor.size = Config.whole(p, "decor.size", Decor.size, 50, 150);
        Decor.firstPerson = Config.flag(p, "decor.firstPerson", Decor.firstPerson);
        Decor.trail = Config.flag(p, "decor.trail", Decor.trail);
        Decor.trailLength = Config.whole(p, "decor.trailLength", Decor.trailLength, 300, 2000);
        Decor.trailWidth = Config.whole(p, "decor.trailWidth", Decor.trailWidth, 50, 200);
        Decor.materialMode = Config.whole(p, "decor.material", Decor.materialMode, 0, 2);
        Decor.rimIntensity = Config.whole(p, "decor.rim", Decor.rimIntensity, 0, 100);
        Decor.matcapPower = Config.whole(p, "decor.rimPower", Decor.matcapPower, 1, 8);
        me.armorhud.core.motion.SpringPetPhysics.inertia = Config.whole(p, "decor.inertia",
            me.armorhud.core.motion.SpringPetPhysics.inertia, 20, 100);
        Decor.astrolabe = Config.flag(p, "decor.astrolabe", Decor.astrolabe);
        Decor.crown = Config.flag(p, "decor.crown", Decor.crown);
        Decor.themeColors = Config.flag(p, "decor.theme", Decor.themeColors);
        // В старых конфигах стиль прыжка мог быть вне нового диапазона — нормализуем.
        JumpWave.style = Math.floorMod(JumpWave.style, JumpWave.STYLES.length);
        if (startup && !p.containsKey("v52")) {
            TargetMarker.style = 0;
            TargetMarker.size = 100;
            TargetMarker.colorMode = 1;
            TargetMarker.hue = 288;
            PlayerGlow.intensity = 120;
            PlayerGlow.thickness = 2;
        }
        // Один раз при переходе на v51: вид как на референсах.
        if (startup && !p.containsKey("v51")) {
            TargetMarker.enabled = true;
            TargetMarker.colorMode = 1;
            TargetMarker.hue = 300;
            PlayerGlow.mode = PlayerGlow.mode == 0 ? 3 : PlayerGlow.mode;
            PlayerGlow.colorMode = 1;
            PlayerGlow.hue = 22;
        }
        // Один раз при переходе на v50: Bloom выключается ради FPS, TargetHUD включается.
        if (startup && !p.containsKey("v50")) {
            Bloom.enabled = false;
            TargetCard.enabled = true;
        }
        // Один раз: старый стандарт кругов прыжка заменяется новым, свои значения не трогаются.
        if (startup && !p.containsKey("jump18") && JumpWave.radius == 12 && JumpWave.duration == 600) {
            JumpWave.radius = 18;
            JumpWave.duration = 900;
        }
        // Один раз: прежние стандартные места накладывались друг на друга.
        if (startup && !p.containsKey("final1")) {
            if (Watermark.enabled) {
                Plate.enabled = false;
            }
            if (MiniPlayer.x == 1 && MiniPlayer.y == 78) {
                MiniPlayer.x = MiniPlayer.DEFAULT_X;
                MiniPlayer.y = MiniPlayer.DEFAULT_Y;
            }
        }
        // Один раз: чистый HUD — водяной знак, хотбар и стеклянные полоски.
        if (startup && !p.containsKey("clean1")) {
            InventoryPanel.enabled = false;
            Config.version = Config.health = Config.armor = Config.direction = false;
            Config.coords = Config.nether = Config.biome = false;
            Config.gameTime = Config.clock = Config.ping = Config.memory = false;
            Features.death = Features.counters = Features.session = Features.keystrokes = false;
            Plate.enabled = Session.enabled = Polish.compass = false;
            Watermark.enabled = GlassBars.enabled = true;
        }
        SmoothUi.chat = Config.flag(p, "smoothChat", SmoothUi.chat);
        SmoothUi.tab = Config.flag(p, "smoothTab", SmoothUi.tab);
        DamageNumbers.enabled = Config.flag(p, "damageNumbers", DamageNumbers.enabled);
        TotemAnim.scale = Config.whole(p, "totem.scale", TotemAnim.scale, 20, 100);
        TotemAnim.speed = Config.whole(p, "totem.speed", TotemAnim.speed, 50, 200);
        TotemAnim.spin = Config.whole(p, "totem.spin", TotemAnim.spin, 0, 100);
        Fonts.smooth = Config.flag(p, "smoothFont", Fonts.smooth);
        CombatFocus.enabled = Config.flag(p, "combatFocus", CombatFocus.enabled);
        HitSparks.amount = Config.whole(p, "sparkAmount", HitSparks.amount, 6, 40);
        var palettes = me.armorhud.core.ThemeEngine.Preset.values();
        me.armorhud.core.ThemeEngine.apply(palettes[Config.whole(p, "effectPalette",
            me.armorhud.core.ThemeEngine.preset().ordinal(), 0, palettes.length - 1)]);
        // Один раз при переходе на релиз v58: Clean PvP.
        if (startup && !p.containsKey("v58")) {
            PlayerGlow.mode = 0;
            FreeLook.enabled = false;
            MotionBlur.enabled = false;
            JumpWave.radius = 12;
            JumpWave.duration = 600;
            JumpWave.themeColor = true;
            HitSparks.style = 0;
            Config.particleColor = 5;
            TargetMarker.colorMode = 3;
        }
        // Один раз при переходе на lux1: мягкая палитра и свечение. Дальше всё меняется в меню.
        if (startup && !p.containsKey("lux1")) {
            Theme.current = 8;
            me.armorhud.core.ThemeEngine.apply(me.armorhud.core.ThemeEngine.Preset.LAVENDER);
            Config.particleColor = 5;
            Trail.color = 0;
            JumpWave.themeColor = true;
            MenuStyle.current = 0;
            BloomFx.strength = 70;
            Glow.power = 75;
            Bloom.intensity = 1;
            Bloom.threshold = 80;
            ParticleGlow.intensity = 80;
            PlayerGlow.intensity = 90;
            PlayerGlow.colorMode = 0;
            TargetMarker.colorMode = 3;
        }
    }

    static void save(Properties p) {
        Config.put(p, "final1", true);
        Config.put(p, "v50", true);
        Config.put(p, "v51", true);
        Config.put(p, "v52", true);
        Config.put(p, "v58", true);
        Config.put(p, "lux1", true);
        Config.put(p, "clean1", true);
        Config.put(p, "smoothFont", Fonts.smooth);
        Config.put(p, "combatFocus", CombatFocus.enabled);
        Config.put(p, "sparkAmount", HitSparks.amount);
        Config.put(p, "effectPalette", me.armorhud.core.ThemeEngine.preset().ordinal());
        Config.put(p, "particleGlow", ParticleGlow.enabled);
        Config.put(p, "particleGlowIntensity", ParticleGlow.intensity);
        Config.put(p, "particleGlowRadius", ParticleGlow.radius);
        Config.put(p, "trailArrows", ProjectileTrail.arrows);
        Config.put(p, "trailPearls", ProjectileTrail.pearls);
        Config.put(p, "trailProjectileWidth", ProjectileTrail.width);
        Config.put(p, "uiSounds", UiSounds.enabled);
        Config.put(p, "uiSoundsVolume", UiSounds.volume);
        Config.put(p, "music.repeat", Music.repeat);
        Config.put(p, "music.hud", Music.hudEnabled);
        Config.put(p, "music.hudScale", Music.hudScale);
        Config.put(p, "jump18", true);
        Config.put(p, "smoothChat", SmoothUi.chat);
        Config.put(p, "smoothTab", SmoothUi.tab);
        Config.put(p, "damageNumbers", DamageNumbers.enabled);
        Config.put(p, "totem.scale", TotemAnim.scale);
        Config.put(p, "totem.speed", TotemAnim.speed);
        Config.put(p, "totem.spin", TotemAnim.spin);
        Config.put(p, "bloomFx", BloomFx.enabled);
        Config.put(p, "decor.companion", Decor.companion);
        Config.put(p, "decor.size", Decor.size);
        Config.put(p, "decor.firstPerson", Decor.firstPerson);
        Config.put(p, "decor.trail", Decor.trail);
        Config.put(p, "decor.trailLength", Decor.trailLength);
        Config.put(p, "decor.trailWidth", Decor.trailWidth);
        Config.put(p, "decor.material", Decor.materialMode);
        Config.put(p, "decor.rim", Decor.rimIntensity);
        Config.put(p, "decor.rimPower", Decor.matcapPower);
        Config.put(p, "decor.inertia", me.armorhud.core.motion.SpringPetPhysics.inertia);
        Config.put(p, "decor.astrolabe", Decor.astrolabe);
        Config.put(p, "decor.crown", Decor.crown);
        Config.put(p, "decor.theme", Decor.themeColors);
        Config.put(p, "bloomFxStrength", BloomFx.strength);
        Config.put(p, "bloomFxNight", BloomFx.nightBoost);
        Config.put(p, "freeLook", FreeLook.enabled);
        Config.put(p, "freeLookToggle", FreeLook.toggleMode);
        Config.put(p, "music.miniX", MiniPlayer.x);
        Config.put(p, "music.miniY", MiniPlayer.y);
    }
}
