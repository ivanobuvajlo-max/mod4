package me.armorhud;

import java.util.Properties;

/** Сохранение визуальных модулей: небо, туман, свечение, меч, анимации, звуки, модели. */
final class ConfigVisuals {
    private ConfigVisuals() {
    }

    static void load(Properties p) {
        EquipmentColorizer.load(p);
        ViewModel.load(p);
        WeaponGlow.items = Config.flag(p, "weapon.glow", WeaponGlow.items);
        WeaponGlow.ghost = Config.flag(p, "weapon.ghost", WeaponGlow.ghost);
        WeaponGlow.sparkles = Config.flag(p, "weapon.sparkles", WeaponGlow.sparkles);
        WeaponGlow.mode = Config.whole(p, "weapon.mode", WeaponGlow.mode, 0, WeaponGlow.MODES.length - 1);
        WeaponGlow.hue = Config.whole(p, "weapon.hue", WeaponGlow.hue, 0, 360);
        WeaponGlow.hue2 = Config.whole(p, "weapon.hue2", WeaponGlow.hue2, 0, 360);
        WeaponGlow.power = Config.whole(p, "weapon.power", WeaponGlow.power, 40, 200);
        WeaponGlow.ghostAlpha = Config.whole(p, "weapon.ghostAlpha", WeaponGlow.ghostAlpha, 10, 80);
        DynamicLight.enabled = Config.flag(p, "dynLight", DynamicLight.enabled);
        DynamicLight.aura = Config.flag(p, "dynLight.aura", DynamicLight.aura);
        DynamicLight.ground = Config.flag(p, "dynLight.ground", DynamicLight.ground);
        DynamicLight.radius = Config.whole(p, "dynLight.radius", DynamicLight.radius, 8, 12);
        DynamicLight.strength = Config.whole(p, "dynLight.strength", DynamicLight.strength, 40, 200);
        HitSparks.style = Config.whole(p, "hitStyle", HitSparks.style, 0, HitSparks.STYLES.length - 1);
        HandGlow.enabled = Config.flag(p, "handGlow", HandGlow.enabled);
        SwordTrail.style = Config.whole(p, "trailStyle", SwordTrail.style, 0, SwordTrail.STYLE_NAMES.length - 1);
        SwordTrail.enabled = Config.flag(p, "swordTrail", SwordTrail.enabled);
        Sword.x = Config.whole(p, "sword.x", Sword.x, -20, 20);
        Sword.y = Config.whole(p, "sword.y", Sword.y, -20, 20);
        Sword.z = Config.whole(p, "sword.z", Sword.z, -20, 20);
        Sword.size = Config.whole(p, "sword.size", Sword.size, 50, 200);
        Sword.rotX = Config.whole(p, "sword.rotX", Sword.rotX, -180, 180);
        Sword.rotY = Config.whole(p, "sword.rotY", Sword.rotY, -180, 180);
        Sword.rotZ = Config.whole(p, "sword.rotZ", Sword.rotZ, -180, 180);
        Sword.enabled = Config.flag(p, "sword.enabled", Sword.enabled);
        Bloom.enabled = Config.flag(p, "bloom2", Bloom.enabled);
        Bloom.radius = Config.whole(p, "bloomRadius", Bloom.radius, 1, 5);
        Bloom.threshold = Config.whole(p, "bloomPercent", Bloom.threshold, 50, 95);
        Bloom.intensity = Config.whole(p, "bloomPower", Bloom.intensity, 1, 5);
        Liquid.enabled = Config.flag(p, "liquidGlass", Liquid.enabled);
        Fog.dust = Config.flag(p, "fogDust", Fog.dust);
        Fog.preset = Config.whole(p, "fog", Fog.preset, 0, Fog.NAMES.length - 1);
        Fog.level = Config.whole(p, "fogLevel", Fog.level, 1, 10);
        Fog.value = Config.whole(p, "fogValue", Fog.value, 0, 100);
        Fog.hue = Config.whole(p, "fogHue", Fog.hue, 0, 360);
        Fog.saturation = Config.whole(p, "fogSat", Fog.saturation, 0, 100);
        Fog.start = Config.whole(p, "fogStart", Fog.start, 0, 512);
        Fog.end = Config.whole(p, "fogEnd", Fog.end, 1, 1024);
        Fog.dustType = Config.whole(p, "dustType", Fog.dustType, 0, Fog.DUST_NAMES.length - 1);
        Fog.dustAmount = Config.whole(p, "dustAmount", Fog.dustAmount, 0, 50);
        Fog.dustRadius = Config.whole(p, "dustRadius", Fog.dustRadius, 1, 64);
        Glow.flow = Config.whole(p, "glowFlow", Glow.flow, 0, 2);
        Glow.power = Config.whole(p, "glowPower", Glow.power, 40, 200);
        Glow.enabled = Config.flag(p, "softGlow", Glow.enabled);
        SunsetSky.shimmer = Config.flag(p, "skyShimmer", SunsetSky.shimmer);
        // Старый конфиг хранил номер встроенной панорамы — переводим в имя файла.
        String[] legacy = {"", "sunset", "aurora", "galaxy_violet", "galaxy_blue", "galaxy_red", "aurora_green",
            "aurora_pink", "dawn_gold", "sunset_fire", "day_clear", "moon_night", "blood_moon"};
        SunsetSky.selected = p.getProperty("sky.file", legacy[Config.whole(p, "panorama", 0, 0, legacy.length - 1)]);
        if (!SunsetSky.selected.matches("[a-z0-9_./-]*")) {
            SunsetSky.selected = "";
        }
        SunsetSky.remembered = p.getProperty("sky.remembered", "");
        if (!SunsetSky.remembered.matches("[a-z0-9_./-]*")) {
            SunsetSky.remembered = "";
        }
        SunsetSky.rotation = Config.whole(p, "sky.rotation", SunsetSky.rotation, 0, 100);
        SunsetSky.brightness = Config.whole(p, "sky.light", SunsetSky.brightness, 20, 100);
        SunsetSky.horizon = Config.whole(p, "sky.horizon", SunsetSky.horizon, -40, 40);
        // Старые профили без ключа выключают подмену времени.
        TimeChanger.mode = Config.whole(p, "timeChanger", 0, 0, TimeChanger.NAMES.length - 1);
        Fog.sync = Config.flag(p, "fogSync", Fog.sync);
        Sky.preset = Config.whole(p, "sky", Sky.preset, 0, Sky.NAMES.length - 1);
        Sky.brightness = Config.decimal(p, "brightness", Sky.brightness, 0.2f, 1.0f);
        Sky.stars = Config.decimal(p, "stars", Sky.stars, 0f, 1f);
        Sky.smooth = Config.flag(p, "sky.smooth", Sky.smooth);
        Sky.transitionSpeed = Config.decimal(p, "sky.transitionSpeed", Sky.transitionSpeed, 0.05f, 1.0f);
        Sky.depth = Config.whole(p, "sky.depth", Sky.depth, 0, 100);
        Sky.customTop = Config.whole(p, "sky.customTop", Sky.customTop, 0, 360);
        Sky.customMid = Config.whole(p, "sky.customMid", Sky.customMid, 0, 360);
        Sky.customHorizon = Config.whole(p, "sky.customHorizon", Sky.customHorizon, 0, 360);
        Sky.hue = Config.whole(p, "sky.hue", Sky.hue, 0, 360);
        Sky.fogSync = Config.whole(p, "sky.fogSync", Sky.fogSync, 0, 100);
        Sky.syncLightNow(); // яркость неба — главная, старый ползунок и туман получают зеркало
        Reflections.hideSky = Config.flag(p, "reflection.hideSky", Reflections.hideSky);
        DeepSky.enabled = Config.flag(p, "deepSky", DeepSky.enabled);
        DeepSky.palette = Config.whole(p, "deepSky.palette", DeepSky.palette, 0, 3);
        DeepSky.power = Config.whole(p, "deepSky.power", DeepSky.power, 20, 100);
        Aurora.enabled = Config.flag(p, "aurora", Aurora.enabled);
        Aurora.onlyNight = Config.flag(p, "auroraNight", Aurora.onlyNight);
        LightDust.enabled = Config.flag(p, "lightDust", LightDust.enabled);
        LightDust.style = Config.whole(p, "lightDust.style", LightDust.style, 0, 4);
        LightDust.amount = Config.whole(p, "lightDust.amount", LightDust.amount, 30, 180);
        for (int i = 0; i < 3; i++) {
            ToolAnim.swing[i] = Config.whole(p, "anim4.swing." + i, ToolAnim.swing[i], 0, ToolAnim.SWING_NAMES.length - 1);
        }
        ToolAnim.block = Config.whole(p, "anim.block", ToolAnim.block, 0, ToolAnim.BLOCK_NAMES.length - 1);
        ToolAnim.thirdPerson = Config.flag(p, "anim.third", ToolAnim.thirdPerson);
        ToolAnim.speed = Config.whole(p, "anim.speed", ToolAnim.speed, 100, 250);
        ToolAnim.curve = Config.whole(p, "anim.curve", ToolAnim.curve, 50, 200);
        ToolAnim.sway = Config.flag(p, "anim.sway", ToolAnim.sway);
        ToolAnim.swayPower = Config.whole(p, "anim.swayPower", ToolAnim.swayPower, 20, 200);
        ToolAnim.lunge = Config.whole(p, "anim.lunge", ToolAnim.lunge, 0, 250);
        ToolAnim.twist = Config.whole(p, "anim.twist", ToolAnim.twist, -45, 45);
        ToolAnim.strength = Config.whole(p, "anim.strength", ToolAnim.strength, 30, 200);
        SlashTrail.enabled = Config.flag(p, "slashTrail", SlashTrail.enabled);
        Fullbright.enabled = Config.flag(p, "fullbright", Fullbright.enabled);
        Music.volume = Config.whole(p, "music.volume", Music.volume, 0, 100);
        Music.shuffle = Config.flag(p, "music.shuffle", Music.shuffle);
        Sounds.hit = Config.whole(p, "hitSound", Sounds.hit, 0, Sounds.NAMES.length - 1);
        Sounds.kill = Config.whole(p, "killSound", Sounds.kill, 0, Sounds.NAMES.length - 1);
        Sounds.volume = Config.whole(p, "soundVolume", Sounds.volume, 10, 100);
        Sounds.pitch = Config.whole(p, "soundPitch", Sounds.pitch, 5, 20);
        for (int i = 0; i < Models.KINDS.length; i++) {
            Models.chosen[i] = Config.whole(p, "model." + i, Models.chosen[i], 0, Models.NAMES[i].length - 1);
        }
        Models.pvp = Config.whole(p, "pvpSword", Models.pvp, 0, Models.PVP_NAMES.length - 1);
        Models.skin = Config.whole(p, "modelSkin", Models.skin, 0, Models.SKIN_NAMES.length - 1);
        Skins.skin = Config.whole(p, "skin", Skins.skin, 0, Skins.NAMES.length - 1);
        Skins.shape = Config.whole(p, "skinShape", Skins.shape, 0, Skins.SHAPES.length - 1);
        Capes.cape = Config.whole(p, "cape", Capes.cape, 0, Capes.NAMES.length - 1);
    }

    static void save(Properties p) {
        EquipmentColorizer.save(p);
        ViewModel.save(p);
        Config.put(p, "weapon.glow", WeaponGlow.items);
        Config.put(p, "weapon.ghost", WeaponGlow.ghost);
        Config.put(p, "weapon.sparkles", WeaponGlow.sparkles);
        Config.put(p, "weapon.mode", WeaponGlow.mode);
        Config.put(p, "weapon.hue", WeaponGlow.hue);
        Config.put(p, "weapon.hue2", WeaponGlow.hue2);
        Config.put(p, "weapon.power", WeaponGlow.power);
        Config.put(p, "weapon.ghostAlpha", WeaponGlow.ghostAlpha);
        Config.put(p, "dynLight", DynamicLight.enabled);
        Config.put(p, "dynLight.aura", DynamicLight.aura);
        Config.put(p, "dynLight.ground", DynamicLight.ground);
        Config.put(p, "dynLight.radius", DynamicLight.radius);
        Config.put(p, "dynLight.strength", DynamicLight.strength);
        Config.put(p, "hitStyle", HitSparks.style);
        Config.put(p, "handGlow", HandGlow.enabled);
        Config.put(p, "trailStyle", SwordTrail.style);
        Config.put(p, "swordTrail", SwordTrail.enabled);
        Config.put(p, "sword.x", Sword.x);
        Config.put(p, "sword.y", Sword.y);
        Config.put(p, "sword.z", Sword.z);
        Config.put(p, "sword.size", Sword.size);
        Config.put(p, "sword.rotX", Sword.rotX);
        Config.put(p, "sword.rotY", Sword.rotY);
        Config.put(p, "sword.rotZ", Sword.rotZ);
        Config.put(p, "sword.enabled", Sword.enabled);
        Config.put(p, "bloom2", Bloom.enabled);
        Config.put(p, "bloomRadius", Bloom.radius);
        Config.put(p, "bloomPercent", Bloom.threshold);
        Config.put(p, "bloomPower", Bloom.intensity);
        Config.put(p, "liquidGlass", Liquid.enabled);
        Config.put(p, "fogDust", Fog.dust);
        Config.put(p, "fog", Fog.preset);
        Config.put(p, "fogLevel", Fog.level);
        Config.put(p, "fogValue", Fog.value);
        Config.put(p, "fogHue", Fog.hue);
        Config.put(p, "fogSat", Fog.saturation);
        Config.put(p, "fogStart", Fog.start);
        Config.put(p, "fogEnd", Fog.end);
        Config.put(p, "dustType", Fog.dustType);
        Config.put(p, "dustAmount", Fog.dustAmount);
        Config.put(p, "dustRadius", Fog.dustRadius);
        Config.put(p, "glowFlow", Glow.flow);
        Config.put(p, "glowPower", Glow.power);
        Config.put(p, "softGlow", Glow.enabled);
        Config.put(p, "skyShimmer", SunsetSky.shimmer);
        Config.put(p, "sky.file", SunsetSky.selected);
        Config.put(p, "sky.remembered", SunsetSky.remembered);
        Config.put(p, "sky.rotation", SunsetSky.rotation);
        Config.put(p, "sky.light", SunsetSky.brightness);
        Config.put(p, "sky.horizon", SunsetSky.horizon);
        Config.put(p, "fogSync", Fog.sync);
        Config.put(p, "timeChanger", TimeChanger.mode);
        Config.put(p, "sky", Sky.preset);
        Config.put(p, "brightness", Sky.brightness);
        Config.put(p, "stars", Sky.stars);
        Config.put(p, "sky.smooth", Sky.smooth);
        Config.put(p, "sky.transitionSpeed", Sky.transitionSpeed);
        Config.put(p, "sky.depth", Sky.depth);
        Config.put(p, "sky.customTop", Sky.customTop);
        Config.put(p, "sky.customMid", Sky.customMid);
        Config.put(p, "sky.customHorizon", Sky.customHorizon);
        Config.put(p, "sky.hue", Sky.hue);
        Config.put(p, "sky.fogSync", Sky.fogSync);
        Config.put(p, "reflection.hideSky", Reflections.hideSky);
        Config.put(p, "deepSky", DeepSky.enabled);
        Config.put(p, "deepSky.palette", DeepSky.palette);
        Config.put(p, "deepSky.power", DeepSky.power);
        Config.put(p, "aurora", Aurora.enabled);
        Config.put(p, "auroraNight", Aurora.onlyNight);
        Config.put(p, "lightDust", LightDust.enabled);
        Config.put(p, "lightDust.style", LightDust.style);
        Config.put(p, "lightDust.amount", LightDust.amount);
        for (int i = 0; i < 3; i++) {
            Config.put(p, "anim4.swing." + i, ToolAnim.swing[i]);
        }
        Config.put(p, "anim.speed", ToolAnim.speed);
        Config.put(p, "anim.block", ToolAnim.block);
        Config.put(p, "anim.third", ToolAnim.thirdPerson);
        Config.put(p, "anim.curve", ToolAnim.curve);
        Config.put(p, "anim.lunge", ToolAnim.lunge);
        Config.put(p, "anim.sway", ToolAnim.sway);
        Config.put(p, "anim.swayPower", ToolAnim.swayPower);
        Config.put(p, "anim.twist", ToolAnim.twist);
        Config.put(p, "anim.strength", ToolAnim.strength);
        Config.put(p, "slashTrail", SlashTrail.enabled);
        Config.put(p, "fullbright", Fullbright.enabled);
        Config.put(p, "music.volume", Music.volume);
        Config.put(p, "music.shuffle", Music.shuffle);
        Config.put(p, "hitSound", Sounds.hit);
        Config.put(p, "killSound", Sounds.kill);
        Config.put(p, "soundVolume", Sounds.volume);
        Config.put(p, "soundPitch", Sounds.pitch);
        for (int i = 0; i < Models.KINDS.length; i++) {
            Config.put(p, "model." + i, Models.chosen[i]);
        }
        Config.put(p, "pvpSword", Models.pvp);
        Config.put(p, "modelSkin", Models.skin);
        Config.put(p, "skin", Skins.skin);
        Config.put(p, "skinShape", Skins.shape);
        Config.put(p, "cape", Capes.cape);
    }
}
