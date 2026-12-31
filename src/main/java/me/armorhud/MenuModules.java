package me.armorhud;

import net.minecraft.client.MinecraftClient;

/** Регистрация модулей вкладок Combat и Particles. */
final class MenuModules {
    private MenuModules() {
    }

    static void combat(MenuScreen m) {
        m.add("Combat", "Combat Focus", "Fades decorations to 15% during fights",
            () -> MenuScreen.onOff(CombatFocus.enabled), d -> CombatFocus.enabled = !CombatFocus.enabled);
        m.add("Combat", "TargetESP", "Neon corners on the nearest player",
            () -> MenuScreen.onOff(TargetMarker.enabled), d -> TargetMarker.enabled = !TargetMarker.enabled);
        m.add("Combat", "ESP Targets", "Players and mobs, or players only",
            () -> TargetMarker.mobs ? "Everyone" : "Players", d -> TargetMarker.mobs = !TargetMarker.mobs);
        m.add("Combat", "ESP Style", "Eleven looks", () -> TargetMarker.STYLES[TargetMarker.style],
            d -> TargetMarker.style = Math.floorMod(TargetMarker.style + d, TargetMarker.STYLES.length));
        m.add("Combat", "ESP Color", "Accent, custom or gradient",
            () -> TargetMarker.COLOR_NAMES[TargetMarker.colorMode],
            d -> TargetMarker.colorMode = Math.floorMod(TargetMarker.colorMode + d, TargetMarker.COLOR_NAMES.length));
        m.slider("Combat", "ESP Hue", 0, 360, 5, () -> TargetMarker.hue, v -> TargetMarker.hue = v, "°");
        m.slider("Combat", "ESP Thickness", 1, 5, 1, () -> TargetMarker.thickness, v -> TargetMarker.thickness = v, "");
        m.slider("Combat", "ESP Corner Size", 70, 160, 5, () -> TargetMarker.size, v -> TargetMarker.size = v, "%");
        m.slider("Combat", "ESP Range", 10, 30, 1, () -> TargetMarker.range, v -> TargetMarker.range = v, " blocks");
        m.add("Combat", "PlayerGlow", "Silhouette glow, never through walls",
            () -> PlayerGlow.NAMES[PlayerGlow.mode],
            d -> PlayerGlow.mode = Math.floorMod(PlayerGlow.mode + d, PlayerGlow.NAMES.length));
        m.add("Combat", "Glow Friends", "Edit the friends list", () -> "EDIT",
            d -> MinecraftClient.getInstance().setScreen(new FriendsScreen(m)));
        m.slider("Combat", "Glow Intensity", 40, 200, 10, () -> PlayerGlow.intensity, v -> PlayerGlow.intensity = v, "%");
        m.slider("Combat", "Glow Thickness", 1, 5, 1, () -> PlayerGlow.thickness, v -> PlayerGlow.thickness = v, "");
        m.add("Combat", "Glow Color", "Accent, custom or gradient",
            () -> PlayerGlow.COLOR_NAMES[PlayerGlow.colorMode],
            d -> PlayerGlow.colorMode = Math.floorMod(PlayerGlow.colorMode + d, PlayerGlow.COLOR_NAMES.length));
        m.slider("Combat", "Glow Hue", 0, 360, 5, () -> PlayerGlow.hue, v -> PlayerGlow.hue = v, "°");
        m.slider("Combat", "Glow Saturation", 0, 100, 5, () -> PlayerGlow.saturation, v -> PlayerGlow.saturation = v, "%");
        m.slider("Combat", "Glow Brightness", 20, 100, 5, () -> PlayerGlow.brightness, v -> PlayerGlow.brightness = v, "%");
        m.add("Combat", "TargetHUD", "Name, armor and items",
            () -> MenuScreen.onOff(TargetCard.enabled), d -> TargetCard.enabled = !TargetCard.enabled);
        m.add("Combat", "Hitmarker", "Cross flash on hit",
            () -> MenuScreen.onOff(Cosmetics.hitmarker), d -> Cosmetics.hitmarker = !Cosmetics.hitmarker);
        m.add("Combat", "Hit Sound", "Click to preview", () -> Sounds.NAMES[Sounds.hit], d -> {
            Sounds.hit = Math.floorMod(Sounds.hit + d, Sounds.NAMES.length);
            Sounds.play(Sounds.hit);
        });
        m.add("Combat", "Kill Sound", "Click to preview", () -> Sounds.NAMES[Sounds.kill], d -> {
            Sounds.kill = Math.floorMod(Sounds.kill + d, Sounds.NAMES.length);
            Sounds.play(Sounds.kill);
        });
        m.slider("Combat", "Sound Volume", 10, 100, 5, () -> Sounds.volume, v -> Sounds.volume = v, "%");
        m.slider("Combat", "Sound Pitch", 5, 20, 1, () -> Sounds.pitch, v -> Sounds.pitch = v, "");
        m.choice("Combat", "ESP Style", TargetMarker.STYLES);
        m.choice("Combat", "ESP Color", TargetMarker.COLOR_NAMES);
        m.choice("Combat", "PlayerGlow", PlayerGlow.NAMES);
        m.choice("Combat", "Glow Color", PlayerGlow.COLOR_NAMES);
        m.choice("Combat", "Hit Sound", Sounds.NAMES);
        m.choice("Combat", "Kill Sound", Sounds.NAMES);
    }

    static void visuals(MenuScreen m) {
        MenuVisuals.register(m);
    }

    static void particles(MenuScreen m) {
        m.add("Particles", "Star Dust", "Soft twinkling motes drifting around you",
            () -> MenuScreen.onOff(Ambient.starDust), d -> Ambient.starDust = !Ambient.starDust);
        m.add("Particles", "HitParticles", "Colored burst on attack",
            () -> MenuScreen.onOff(Config.particles), d -> Config.particles = !Config.particles);
        m.add("Particles", "Particle Style", "LMB next, RMB previous",
            () -> HitSparks.STYLES[HitSparks.style],
            d -> HitSparks.style = Math.floorMod(HitSparks.style + d, HitSparks.STYLES.length));
        m.add("Particles", "Hit Stars", "Glowing stars on hit, more on crits",
            () -> MenuScreen.onOff(HitSparks.stars), d -> HitSparks.stars = !HitSparks.stars);
        m.add("Particles", "Particle Color", "Effect color",
            () -> HitParticles.COLOR_NAMES[Config.particleColor],
            d -> Config.particleColor = Math.floorMod(Config.particleColor + d, HitParticles.COLOR_NAMES.length));
        m.slider("Particles", "Spark Count", 6, 40, 1, () -> HitSparks.amount, v -> HitSparks.amount = v, "");
        m.add("Visuals", "JumpCircles", "Wave on jump and landing",
            () -> MenuScreen.onOff(JumpWave.enabled), d -> JumpWave.enabled = !JumpWave.enabled);
        m.add("Visuals", "Jump Style", "LMB next, RMB previous",
            () -> JumpWave.STYLES[JumpWave.style],
            d -> JumpWave.style = Math.floorMod(JumpWave.style + d, JumpWave.STYLES.length));
        m.slider("Visuals", "Jump Radius", 5, 25, 1, () -> JumpWave.radius, v -> JumpWave.radius = v, " /10 bl");
        m.slider("Visuals", "Jump Hue", 0, 360, 5, () -> JumpWave.hue, v -> JumpWave.hue = v, "°");
        m.add("Visuals", "Jump Theme Color", "Use the theme color",
            () -> MenuScreen.onOff(JumpWave.themeColor), d -> JumpWave.themeColor = !JumpWave.themeColor);
        m.slider("Visuals", "Jump Duration", 300, 2000, 100, () -> JumpWave.duration, v -> JumpWave.duration = v, " ms");
        m.slider("Visuals", "Jump Fade Speed", 50, 200, 10, () -> JumpWave.fadeSpeed, v -> JumpWave.fadeSpeed = v, "%");
        m.add("Visuals", "Jump Effect", "LMB next, RMB previous",
            () -> Movement.JUMP_NAMES[Movement.jumpEffect],
            d -> Movement.jumpEffect = Math.floorMod(Movement.jumpEffect + d, Movement.JUMP_NAMES.length));
        m.add("Particles", "Arrow Line", "Own arrows, fades in 10 s",
            () -> Lines.ARROW_NAMES[Lines.arrowMode], d -> Lines.arrowMode = Math.floorMod(Lines.arrowMode + d, 3));
        m.add("Particles", "Hit Bubble", "LMB next, RMB previous",
            () -> Bubbles.STYLES[Bubbles.style],
            d -> Bubbles.style = Math.floorMod(Bubbles.style + d, Bubbles.STYLES.length));
        m.slider("Particles", "Bubble Size", 50, 200, 10, () -> Bubbles.size, v -> Bubbles.size = v, "%");
        m.add("Particles", "LightDust", "Glowing particles around you",
            () -> MenuScreen.onOff(LightDust.enabled), d -> LightDust.enabled = !LightDust.enabled);
        m.add("Particles", "Dust Style", "LMB next, RMB previous",
            () -> LightDust.NAMES[LightDust.style],
            d -> LightDust.style = Math.floorMod(LightDust.style + d, LightDust.NAMES.length));
        m.slider("Particles", "Dust Amount", 30, 180, 10, () -> LightDust.amount, v -> LightDust.amount = v, "");
        m.add("Particles", "Fog Dust", "Floating motes",
            () -> MenuScreen.onOff(Fog.dust), d -> Fog.dust = !Fog.dust);
        m.add("Particles", "Dust Type", "LMB next, RMB previous",
            () -> Fog.DUST_NAMES[Fog.dustType],
            d -> Fog.dustType = Math.floorMod(Fog.dustType + d, Fog.DUST_NAMES.length));
        m.slider("Particles", "Dust Per Tick", 0, 50, 1, () -> Fog.dustAmount, v -> Fog.dustAmount = v, "");
        m.slider("Particles", "Dust Radius", 1, 64, 1, () -> Fog.dustRadius, v -> Fog.dustRadius = v, "");
        m.add("Particles", "Particle Bloom", "Bloom halo on crits, potions, portals, explosions",
            () -> MenuScreen.onOff(ParticleGlow.enabled), d -> ParticleGlow.enabled = !ParticleGlow.enabled);
        m.slider("Particles", "Particle Bloom Intensity", 40, 200, 10, () -> ParticleGlow.intensity, v -> ParticleGlow.intensity = v, "%");
        m.slider("Particles", "Particle Bloom Radius", 1, 5, 1, () -> ParticleGlow.radius, v -> ParticleGlow.radius = v, "");
        m.add("Particles", "Arrow Trails", "Glowing trail behind arrows",
            () -> MenuScreen.onOff(ProjectileTrail.arrows), d -> ProjectileTrail.arrows = !ProjectileTrail.arrows);
        m.add("Particles", "Pearl Trails", "Glowing trail behind ender pearls",
            () -> MenuScreen.onOff(ProjectileTrail.pearls), d -> ProjectileTrail.pearls = !ProjectileTrail.pearls);
        m.slider("Particles", "Projectile Width", 50, 200, 10, () -> ProjectileTrail.width, v -> ProjectileTrail.width = v, "%");
        m.choice("Particles", "Particle Style", HitSparks.STYLES);
        m.choice("Particles", "Particle Color", HitParticles.COLOR_NAMES);
        m.choice("Visuals", "Jump Style", JumpWave.STYLES);
        m.choice("Visuals", "Jump Effect", Movement.JUMP_NAMES);
        m.choice("Particles", "Arrow Line", Lines.ARROW_NAMES);
        m.choice("Particles", "Hit Bubble", Bubbles.STYLES);
        m.choice("Particles", "Dust Style", LightDust.NAMES);
        m.choice("Particles", "Dust Type", Fog.DUST_NAMES);
    }
}
