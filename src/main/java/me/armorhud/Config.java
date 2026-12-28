package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Сохранение настроек в config/armorhud.properties. */
public class Config {
    public static boolean version = true;
    public static boolean health = true;
    public static boolean armor = true;
    public static boolean fps = true;
    public static boolean coords = false;
    public static boolean particles = true;
    public static int particleColor = 0;
    public static boolean warnings = true, nether = false, direction = true, biome = false;
    public static boolean gameTime = false, clock = false, ping = false, memory = false;

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud.properties");
    }

    public static void load() {
        // При первом запуске файла ещё нет — остаются значения по умолчанию.
        if (!Files.exists(file())) {
            return;
        }

        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file())) {
            p.load(reader);
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            return;
        }

        version = flag(p, "version", version);
        health = flag(p, "health", health);
        armor = flag(p, "armor", armor);
        fps = flag(p, "fps", fps);
        coords = flag(p, "coords", coords);
        particles = flag(p, "particles", particles);
        HitSparks.style = whole(p, "sparkStyle", HitSparks.style, 0, HitSparks.STYLES.length - 1);
        HandGlow.enabled = flag(p, "handGlow", HandGlow.enabled);
        SwordTrail.style = whole(p, "trailStyle", SwordTrail.style, 0, SwordTrail.STYLE_NAMES.length - 1);
        SwordTrail.enabled = flag(p, "swordTrail", SwordTrail.enabled);
        warnings = flag(p, "warnings", warnings);
        nether = flag(p, "nether", nether);
        direction = flag(p, "direction", direction);
        biome = flag(p, "biome", biome);
        gameTime = flag(p, "gameTime", gameTime);
        clock = flag(p, "clock", clock);
        ping = flag(p, "ping", ping);
        memory = flag(p, "memory", memory);
        Extras.smoothZoom = flag(p, "smoothZoom", Extras.smoothZoom);
        Extras.indicator = flag(p, "indicator", Extras.indicator);
        for (HudGroup group : HudGroup.values()) {
            group.dx = whole(p, group.name() + ".dx", 0, -4000, 4000);
            group.dy = whole(p, group.name() + ".dy", 0, -4000, 4000);
        }
        Sword.x = whole(p, "sword.x", Sword.x, -20, 20);
        Sword.y = whole(p, "sword.y", Sword.y, -20, 20);
        Sword.z = whole(p, "sword.z", Sword.z, -20, 20);
        Sword.size = whole(p, "sword.size", Sword.size, 50, 200);
        Sword.rotX = whole(p, "sword.rotX", Sword.rotX, -180, 180);
        Sword.rotY = whole(p, "sword.rotY", Sword.rotY, -180, 180);
        Sword.rotZ = whole(p, "sword.rotZ", Sword.rotZ, -180, 180);
        Sword.enabled = flag(p, "sword.enabled", Sword.enabled);
        Bloom.enabled = flag(p, "bloom2", Bloom.enabled);
        Liquid.enabled = flag(p, "liquidGlass", Liquid.enabled);
        Fog.dust = flag(p, "fogDust", Fog.dust);
        Fog.preset = whole(p, "fog", Fog.preset, 0, Fog.NAMES.length - 1);
        Fog.level = whole(p, "fogLevel", Fog.level, 1, 10);
        Fog.value = whole(p, "fogValue", Fog.value, 0, 100);
        Fog.hue = whole(p, "fogHue", Fog.hue, 0, 360);
        Fog.saturation = whole(p, "fogSat", Fog.saturation, 0, 100);
        Fog.start = whole(p, "fogStart", Fog.start, 0, 512);
        Fog.end = whole(p, "fogEnd", Fog.end, 1, 1024);
        Fog.dustType = whole(p, "dustType", Fog.dustType, 0, Fog.DUST_NAMES.length - 1);
        Fog.dustAmount = whole(p, "dustAmount", Fog.dustAmount, 0, 50);
        Fog.dustRadius = whole(p, "dustRadius", Fog.dustRadius, 1, 64);
        Glow.flow = whole(p, "glowFlow", Glow.flow, 0, 2);
        SunsetSky.shimmer = flag(p, "skyShimmer", SunsetSky.shimmer);
        Bloom.radius = whole(p, "bloomRadius", Bloom.radius, 1, 5);
        Bloom.threshold = whole(p, "bloomThreshold", Bloom.threshold, 1, 5);
        Bloom.intensity = whole(p, "bloomPower", Bloom.intensity, 1, 5);
        for (int i = 0; i < 3; i++) {
            ToolAnim.swing[i] = whole(p, "anim4.swing." + i, ToolAnim.swing[i], 0, ToolAnim.SWING_NAMES.length - 1);
        }
        Music.volume = whole(p, "music.volume", Music.volume, 0, 100);
        Music.shuffle = flag(p, "music.shuffle", Music.shuffle);
        SunsetSky.kind = whole(p, "panorama", SunsetSky.kind, 0, SunsetSky.NAMES.length - 1);
        Glow.power = whole(p, "glowPower", Glow.power, 40, 200);
        SlashTrail.enabled = flag(p, "slashTrail", SlashTrail.enabled);
        Glow.enabled = flag(p, "softGlow", Glow.enabled);
        Fullbright.enabled = flag(p, "fullbright", Fullbright.enabled);
        ToolAnim.speed = whole(p, "anim.speed", ToolAnim.speed, 100, 250);
        ToolAnim.curve = whole(p, "anim.curve", ToolAnim.curve, 50, 200);
        ToolAnim.lunge = whole(p, "anim.lunge", ToolAnim.lunge, 0, 250);
        ToolAnim.twist = whole(p, "anim.twist", ToolAnim.twist, -45, 45);
        ToolAnim.strength = whole(p, "anim.strength", ToolAnim.strength, 30, 200);
        Sounds.hit = whole(p, "hitSound", Sounds.hit, 0, Sounds.NAMES.length - 1);
        Sounds.kill = whole(p, "killSound", Sounds.kill, 0, Sounds.NAMES.length - 1);
        Sounds.volume = whole(p, "soundVolume", Sounds.volume, 10, 100);
        Sounds.pitch = whole(p, "soundPitch", Sounds.pitch, 5, 20);
        for (int i = 0; i < Models.KINDS.length; i++) {
            Models.chosen[i] = whole(p, "model." + i, Models.chosen[i], 0, Models.NAMES[i].length - 1);
        }
        Aura.enemy = whole(p, "aura.enemy", Aura.enemy, 0, Aura.NAMES.length - 1);
        Aura.self = whole(p, "aura.self", Aura.self, 0, Aura.NAMES.length - 1);
        Aura.beam = flag(p, "aura.beam", Aura.beam);
        Skins.skin = whole(p, "skin", Skins.skin, 0, Skins.NAMES.length - 1);
        Skins.shape = whole(p, "skinShape", Skins.shape, 0, Skins.SHAPES.length - 1);
        Models.pvp = whole(p, "pvpSword", Models.pvp, 0, Models.PVP_NAMES.length - 1);
        Models.skin = whole(p, "modelSkin", Models.skin, 0, Models.SKIN_NAMES.length - 1);
        Features.keystrokes = flag(p, "keystrokes", Features.keystrokes);
        Features.counters = flag(p, "counters", Features.counters);
        Features.session = flag(p, "session", Features.session);
        Features.death = flag(p, "death", Features.death);
        Features.lowFire = flag(p, "lowFire", Features.lowFire);
        Features.lowShield = flag(p, "lowShield", Features.lowShield);
        Features.noHurtTilt = flag(p, "noHurtTilt", Features.noHurtTilt);
        Style.scale = whole(p, "scale", Style.scale, 70, 150);
        Style.textColor = whole(p, "textColor", Style.textColor, 0, 5);
        Style.outlineColor = whole(p, "outlineColor", Style.outlineColor, 0, 5);
        Style.outlineWidth = whole(p, "outlineWidth", Style.outlineWidth, 1, 4);
        Movement.jumpEffect = whole(p, "jumpEffect", Movement.jumpEffect, 0, Movement.JUMP_NAMES.length - 1);
        Lines.arrowMode = whole(p, "arrowMode", Lines.arrowMode, 0, 2);
        Style.background = flag(p, "background", Style.background);
        Style.targetColor = flag(p, "targetColor", Style.targetColor);
        Theme.current = whole(p, "theme", Theme.current, 0, Theme.NAMES.length - 1);
        Plate.enabled = flag(p, "plate", Plate.enabled);
        Session.enabled = flag(p, "sessionCard", Session.enabled);
        Notifications.enabled = flag(p, "notifications", Notifications.enabled);
        Effects.aura = flag(p, "aura", Effects.aura);
        Polish.stretchX = whole(p, "stretchX", Polish.stretchX, 100, 160);
        Polish.stretchY = whole(p, "stretchY", Polish.stretchY, 100, 160);
        Polish.compass = flag(p, "compass", Polish.compass);
        Boost.smart = flag(p, "smartFps", Boost.smart);
        Boost.target = whole(p, "targetFps", Boost.target, 30, 144);
        Boost.ceiling = whole(p, "viewCeiling", Boost.ceiling, 0, 32);
        Polish.liteMode = whole(p, "liteMode", Polish.liteMode, 0, 2);
        Polish.lowHealth = flag(p, "lowHealth", Polish.lowHealth);
        Cosmetics.hat = flag(p, "hat", Cosmetics.hat);
        Cosmetics.halo = flag(p, "halo", Cosmetics.halo);
        Cosmetics.haloStyle = whole(p, "haloStyle", Cosmetics.haloStyle, 0, 2);
        Cosmetics.hatStyle = whole(p, "hatStyle", Cosmetics.hatStyle, 0, 2);
        JumpWave.enabled = flag(p, "jumpWave", JumpWave.enabled);
        JumpWave.style = whole(p, "jumpWave.style", JumpWave.style, 0, 3);
        JumpWave.radius = whole(p, "jumpWave.radius", JumpWave.radius, 3, 10);
        JumpWave.hue = whole(p, "jumpWave.hue", JumpWave.hue, 0, 360);
        JumpWave.themeColor = flag(p, "jumpWave.theme", JumpWave.themeColor);
        JumpWave.duration = whole(p, "jumpWave.duration", JumpWave.duration, 500, 2000);
        DeepSky.enabled = flag(p, "deepSky", DeepSky.enabled);
        DeepSky.palette = whole(p, "deepSky.palette", DeepSky.palette, 0, 3);
        DeepSky.power = whole(p, "deepSky.power", DeepSky.power, 20, 100);
        LightDust.enabled = flag(p, "lightDust", LightDust.enabled);
        LightDust.style = whole(p, "lightDust.style", LightDust.style, 0, 4);
        LightDust.amount = whole(p, "lightDust.amount", LightDust.amount, 30, 180);
        Cosmetics.landing = flag(p, "landing", Cosmetics.landing);
        Cosmetics.hitmarker = flag(p, "hitmarker", Cosmetics.hitmarker);
        Cosmetics.weather = whole(p, "weather", Cosmetics.weather, 0, Cosmetics.WEATHER_NAMES.length - 1);
        Trail.style = whole(p, "trailStyle", Trail.style, 0, Trail.STYLES.length - 1);
        Trail.color = whole(p, "trailColor", Trail.color, 0, Trail.COLORS.length - 1);
        Trail.hue = whole(p, "trailHue", Trail.hue, 0, 360);
        Trail.hue2 = whole(p, "trailHue2", Trail.hue2, 0, 360);
        Trail.length = whole(p, "trailLength", Trail.length, 300, 2000);
        Trail.width = whole(p, "trailWidth", Trail.width, 50, 200);
        Trail.speed = whole(p, "trailSpeed", Trail.speed, 0, 200);
        Cosmetics.killEffect = whole(p, "killEffect", Cosmetics.killEffect, 0, Cosmetics.KILL_NAMES.length - 1);
        Wings.style = whole(p, "wingStyle", Wings.style, 0, Wings.STYLES.length - 1);
        Wings.color = whole(p, "wingColor", Wings.color, 0, Wings.COLOR_NAMES.length - 1);
        Wings.animation = whole(p, "wingAnimation", Wings.animation, 0, Wings.ANIMATIONS.length - 1);
        Wings.size = whole(p, "wingSize", Wings.size, 60, 160);
        Wings.sparks = flag(p, "wingSparks", Wings.sparks);
        Wings.glow = flag(p, "wingGlow", Wings.glow);
        Ambient.cubes = flag(p, "cubes", Ambient.cubes);
        Ambient.circle = flag(p, "circle", Ambient.circle);
        Capes.cape = whole(p, "cape", Capes.cape, 0, Capes.NAMES.length - 1);
        InventoryPanel.enabled = flag(p, "invPanel", InventoryPanel.enabled);
        InventoryPanel.x = whole(p, "invPanelX", InventoryPanel.x, 0, 100);
        InventoryPanel.y = whole(p, "invPanelY", InventoryPanel.y, 0, 100);
        Hotbar.style = whole(p, "hotbarStyle", Hotbar.style, 0, HotbarArt.NAMES.length - 1);
        Hotbar.color = whole(p, "hotbarColor", Hotbar.color, 0, Hotbar.COLOR_NAMES.length - 1);
        HudTweaks.scoreX = whole(p, "hud.scoreX", HudTweaks.scoreX, -300, 100);
        HudTweaks.scoreY = whole(p, "hud.scoreY", HudTweaks.scoreY, -150, 150);
        HudTweaks.scoreSize = whole(p, "hud.scoreSize", HudTweaks.scoreSize, 50, 150);
        HudTweaks.bossY = whole(p, "hud.bossY", HudTweaks.bossY, 0, 200);
        HudTweaks.bossSize = whole(p, "hud.bossSize", HudTweaks.bossSize, 50, 150);
        HudTweaks.chatX = whole(p, "hud.chatX", HudTweaks.chatX, 0, 300);
        HudTweaks.chatY = whole(p, "hud.chatY", HudTweaks.chatY, -200, 30);
        HudTweaks.health = whole(p, "hud.health", HudTweaks.health, 0, 2);
        HudTweaks.scoreboard = flag(p, "hud.scoreboard", HudTweaks.scoreboard);
        HudTweaks.bossbar = flag(p, "hud.bossbar", HudTweaks.bossbar);
        PlayerGlow.mode = whole(p, "playerGlow", PlayerGlow.mode, 0, PlayerGlow.NAMES.length - 1);
        Bubbles.style = whole(p, "bubbleStyle", Bubbles.style, 0, Bubbles.STYLES.length - 1);
        Bubbles.size = whole(p, "bubbleSize", Bubbles.size, 50, 200);
        TargetMarker.style = whole(p, "targetStyle", TargetMarker.style, 0, TargetMarker.STYLES.length - 1);
        TargetMarker.color = whole(p, "targetMarkerColor", TargetMarker.color, 0, TargetMarker.COLOR_NAMES.length - 1);
        TargetMarker.speed = whole(p, "targetSpeed", TargetMarker.speed, 30, 250);
        TargetMarker.size = whole(p, "targetSize", TargetMarker.size, 70, 160);
        TargetMarker.hitFlash = flag(p, "targetFlash", TargetMarker.hitFlash);
        TargetCard.enabled = flag(p, "targetCard", TargetCard.enabled);
        Aurora.enabled = flag(p, "aurora", Aurora.enabled);
        Aurora.onlyNight = flag(p, "auroraNight", Aurora.onlyNight);
        MenuScreen.blur = flag(p, "menuBlur", MenuScreen.blur);
        MainMenuScreen.enabled = flag(p, "mainMenu", MainMenuScreen.enabled);
        particleColor = whole(p, "particleColor", particleColor, 0, 4);

        Sky.preset = whole(p, "sky", Sky.preset, 0, Sky.NAMES.length - 1);
        Sky.brightness = decimal(p, "brightness", Sky.brightness, 0.2f, 2.0f);
        Sky.stars = decimal(p, "stars", Sky.stars, 0f, 1f);

        Extras.zoomPower = whole(p, "zoomPower", Extras.zoomPower, 2, 10);
        Extras.shape = whole(p, "shape", Extras.shape, 0, 3);
        Extras.color = whole(p, "color", Extras.color, 0, 5);
        Extras.size = whole(p, "size", Extras.size, 1, 12);
        Extras.gap = whole(p, "gap", Extras.gap, 0, 8);
        Extras.thickness = whole(p, "thickness", Extras.thickness, 1, 4);
        Extras.effects = flag(p, "effects", Extras.effects);
        Extras.crosshair = flag(p, "crosshair", Extras.crosshair);
        HudExtras.saturation = flag(p, "saturation", HudExtras.saturation);
        HudExtras.pickups = flag(p, "pickups", HudExtras.pickups);
        HudExtras.cooldowns = flag(p, "cooldowns", HudExtras.cooldowns);
    }

    private static boolean flag(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, String.valueOf(fallback)));
    }

    /** Целое число в пределах min..max. Испорченное значение не ломает остальные. */
    private static int whole(Properties p, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(p.getProperty(key, String.valueOf(fallback)));
            return Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float decimal(Properties p, String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(p.getProperty(key, String.valueOf(fallback)));
            return Float.isNaN(value) ? fallback : Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void save() {
        Properties p = new Properties();
        put(p, "version", version);
        put(p, "health", health);
        put(p, "armor", armor);
        put(p, "fps", fps);
        put(p, "coords", coords);
        put(p, "particles", particles);
        put(p, "sparkStyle", HitSparks.style);
        put(p, "handGlow", HandGlow.enabled);
        put(p, "trailStyle", SwordTrail.style);
        put(p, "swordTrail", SwordTrail.enabled);
        put(p, "warnings", warnings);
        put(p, "nether", nether);
        put(p, "direction", direction);
        put(p, "biome", biome);
        put(p, "gameTime", gameTime);
        put(p, "clock", clock);
        put(p, "ping", ping);
        put(p, "memory", memory);
        put(p, "smoothZoom", Extras.smoothZoom);
        put(p, "indicator", Extras.indicator);
        for (HudGroup group : HudGroup.values()) {
            put(p, group.name() + ".dx", group.dx);
            put(p, group.name() + ".dy", group.dy);
        }
        put(p, "sword.x", Sword.x);
        put(p, "sword.y", Sword.y);
        put(p, "sword.z", Sword.z);
        put(p, "sword.size", Sword.size);
        put(p, "sword.rotX", Sword.rotX);
        put(p, "sword.rotY", Sword.rotY);
        put(p, "sword.rotZ", Sword.rotZ);
        put(p, "sword.enabled", Sword.enabled);
        put(p, "bloom2", Bloom.enabled);
        put(p, "liquidGlass", Liquid.enabled);
        put(p, "glowFlow", Glow.flow);
        put(p, "skyShimmer", SunsetSky.shimmer);
        put(p, "bloomRadius", Bloom.radius);
        put(p, "bloomPower", Bloom.intensity);
        put(p, "fogStart", Fog.start);
        put(p, "fogEnd", Fog.end);
        put(p, "fogSat", Fog.saturation);
        put(p, "fog", Fog.preset);
        put(p, "fogLevel", Fog.level);
        put(p, "fogValue", Fog.value);
        put(p, "bloomThreshold", Bloom.threshold);
        put(p, "fogDust", Fog.dust);
        put(p, "fogHue", Fog.hue);
        put(p, "dustType", Fog.dustType);
        put(p, "dustAmount", Fog.dustAmount);
        put(p, "dustRadius", Fog.dustRadius);
        for (int i = 0; i < 3; i++) {
            put(p, "anim4.swing." + i, ToolAnim.swing[i]);
        }
        put(p, "music.volume", Music.volume);
        put(p, "music.shuffle", Music.shuffle);
        put(p, "panorama", SunsetSky.kind);
        put(p, "glowPower", Glow.power);
        put(p, "slashTrail", SlashTrail.enabled);
        put(p, "softGlow", Glow.enabled);
        put(p, "fullbright", Fullbright.enabled);
        put(p, "anim.speed", ToolAnim.speed);
        put(p, "anim.curve", ToolAnim.curve);
        put(p, "anim.lunge", ToolAnim.lunge);
        put(p, "anim.twist", ToolAnim.twist);
        put(p, "anim.strength", ToolAnim.strength);
        put(p, "hitSound", Sounds.hit);
        put(p, "killSound", Sounds.kill);
        put(p, "soundVolume", Sounds.volume);
        put(p, "soundPitch", Sounds.pitch);
        for (int i = 0; i < Models.KINDS.length; i++) {
            put(p, "model." + i, Models.chosen[i]);
        }
        put(p, "modelSkin", Models.skin);
        put(p, "pvpSword", Models.pvp);
        put(p, "aura.enemy", Aura.enemy);
        put(p, "aura.self", Aura.self);
        put(p, "aura.beam", Aura.beam);
        put(p, "skin", Skins.skin);
        put(p, "skinShape", Skins.shape);
        put(p, "keystrokes", Features.keystrokes);
        put(p, "counters", Features.counters);
        put(p, "session", Features.session);
        put(p, "death", Features.death);
        put(p, "lowFire", Features.lowFire);
        put(p, "lowShield", Features.lowShield);
        put(p, "noHurtTilt", Features.noHurtTilt);
        put(p, "scale", Style.scale);
        put(p, "textColor", Style.textColor);
        put(p, "outlineColor", Style.outlineColor);
        put(p, "outlineWidth", Style.outlineWidth);
        put(p, "jumpEffect", Movement.jumpEffect);
        put(p, "arrowMode", Lines.arrowMode);
        put(p, "background", Style.background);
        put(p, "targetColor", Style.targetColor);
        put(p, "theme", Theme.current);
        put(p, "plate", Plate.enabled);
        put(p, "sessionCard", Session.enabled);
        put(p, "notifications", Notifications.enabled);
        put(p, "aura", Effects.aura);
        put(p, "stretchX", Polish.stretchX);
        put(p, "stretchY", Polish.stretchY);
        put(p, "compass", Polish.compass);
        put(p, "smartFps", Boost.smart);
        put(p, "targetFps", Boost.target);
        put(p, "viewCeiling", Boost.ceiling);
        put(p, "liteMode", Polish.liteMode);
        put(p, "lowHealth", Polish.lowHealth);
        put(p, "hat", Cosmetics.hat);
        put(p, "halo", Cosmetics.halo);
        put(p, "haloStyle", Cosmetics.haloStyle);
        put(p, "hatStyle", Cosmetics.hatStyle);
        put(p, "jumpWave", JumpWave.enabled);
        put(p, "jumpWave.style", JumpWave.style);
        put(p, "jumpWave.radius", JumpWave.radius);
        put(p, "jumpWave.hue", JumpWave.hue);
        put(p, "jumpWave.theme", JumpWave.themeColor);
        put(p, "jumpWave.duration", JumpWave.duration);
        put(p, "deepSky", DeepSky.enabled);
        put(p, "deepSky.palette", DeepSky.palette);
        put(p, "deepSky.power", DeepSky.power);
        put(p, "lightDust", LightDust.enabled);
        put(p, "lightDust.style", LightDust.style);
        put(p, "lightDust.amount", LightDust.amount);
        put(p, "landing", Cosmetics.landing);
        put(p, "hitmarker", Cosmetics.hitmarker);
        put(p, "weather", Cosmetics.weather);
        put(p, "trailStyle", Trail.style);
        put(p, "trailColor", Trail.color);
        put(p, "trailHue", Trail.hue);
        put(p, "trailHue2", Trail.hue2);
        put(p, "trailLength", Trail.length);
        put(p, "trailWidth", Trail.width);
        put(p, "trailSpeed", Trail.speed);
        put(p, "killEffect", Cosmetics.killEffect);
        put(p, "wingStyle", Wings.style);
        put(p, "wingColor", Wings.color);
        put(p, "wingAnimation", Wings.animation);
        put(p, "wingSize", Wings.size);
        put(p, "wingSparks", Wings.sparks);
        put(p, "wingGlow", Wings.glow);
        put(p, "cubes", Ambient.cubes);
        put(p, "circle", Ambient.circle);
        put(p, "cape", Capes.cape);
        put(p, "invPanel", InventoryPanel.enabled);
        put(p, "invPanelX", InventoryPanel.x);
        put(p, "invPanelY", InventoryPanel.y);
        put(p, "hotbarStyle", Hotbar.style);
        put(p, "hotbarColor", Hotbar.color);
        put(p, "hud.scoreX", HudTweaks.scoreX);
        put(p, "hud.scoreY", HudTweaks.scoreY);
        put(p, "hud.scoreSize", HudTweaks.scoreSize);
        put(p, "hud.bossY", HudTweaks.bossY);
        put(p, "hud.bossSize", HudTweaks.bossSize);
        put(p, "hud.chatX", HudTweaks.chatX);
        put(p, "hud.chatY", HudTweaks.chatY);
        put(p, "hud.health", HudTweaks.health);
        put(p, "hud.scoreboard", HudTweaks.scoreboard);
        put(p, "hud.bossbar", HudTweaks.bossbar);
        put(p, "playerGlow", PlayerGlow.mode);
        put(p, "bubbleStyle", Bubbles.style);
        put(p, "bubbleSize", Bubbles.size);
        put(p, "targetStyle", TargetMarker.style);
        put(p, "targetMarkerColor", TargetMarker.color);
        put(p, "targetSpeed", TargetMarker.speed);
        put(p, "targetSize", TargetMarker.size);
        put(p, "targetFlash", TargetMarker.hitFlash);
        put(p, "targetCard", TargetCard.enabled);
        put(p, "aurora", Aurora.enabled);
        put(p, "auroraNight", Aurora.onlyNight);
        put(p, "menuBlur", MenuScreen.blur);
        put(p, "mainMenu", MainMenuScreen.enabled);
        put(p, "particleColor", particleColor);
        put(p, "sky", Sky.preset);
        put(p, "brightness", Sky.brightness);
        put(p, "stars", Sky.stars);
        put(p, "zoomPower", Extras.zoomPower);
        put(p, "shape", Extras.shape);
        put(p, "color", Extras.color);
        put(p, "size", Extras.size);
        put(p, "gap", Extras.gap);
        put(p, "thickness", Extras.thickness);
        put(p, "effects", Extras.effects);
        put(p, "crosshair", Extras.crosshair);
        put(p, "saturation", HudExtras.saturation);
        put(p, "pickups", HudExtras.pickups);
        put(p, "cooldowns", HudExtras.cooldowns);

        try (Writer writer = Files.newBufferedWriter(file())) {
            p.store(writer, "Armor HUD");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void put(Properties p, String key, Object value) {
        p.setProperty(key, String.valueOf(value));
    }
}
