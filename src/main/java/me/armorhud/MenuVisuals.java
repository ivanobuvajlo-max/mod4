package me.armorhud;

/** Регистрация модулей вкладки Visuals: небо, туман, свечение, меч, анимации, косметика. */
final class MenuVisuals {
    private MenuVisuals() {
    }

    static void register(MenuScreen m) {
        m.add("Visuals", "Companion", "A living friend that follows you", () -> Decor.COMPANIONS[Decor.companion],
            d -> Decor.companion = Math.floorMod(Decor.companion + d, Decor.COMPANIONS.length));
        m.choice("Visuals", "Companion", Decor.COMPANIONS);
        m.slider("Visuals", "Companion Size", 50, 150, 5, () -> Decor.size, v -> Decor.size = v, "%");
        m.add("Visuals", "Companion Trail", "Smooth ribbon behind the whale or under the jellyfish",
            () -> MenuScreen.onOff(Decor.trail), d -> Decor.trail = !Decor.trail);
        m.slider("Visuals", "Companion Trail Length", 300, 2000, 100, () -> Decor.trailLength, v -> Decor.trailLength = v, " ms");
        m.slider("Visuals", "Companion Trail Width", 50, 200, 10, () -> Decor.trailWidth, v -> Decor.trailWidth = v, "%");
        m.slider("Visuals", "Companion Inertia", 20, 100, 5,
            () -> me.armorhud.core.motion.SpringPetPhysics.inertia,
            v -> me.armorhud.core.motion.SpringPetPhysics.inertia = v, "%");
        m.add("Visuals", "Companion Material", "Metal or glass shading with rim light",
            () -> Decor.MATERIALS[Decor.materialMode],
            d -> Decor.materialMode = Math.floorMod(Decor.materialMode + d, Decor.MATERIALS.length));
        m.choice("Visuals", "Companion Material", Decor.MATERIALS);
        m.slider("Visuals", "Rim Light", 0, 100, 5, () -> Decor.rimIntensity, v -> Decor.rimIntensity = v, "%");
        m.slider("Visuals", "Rim Power", 1, 8, 1, () -> Decor.matcapPower, v -> Decor.matcapPower = v, "");
        m.add("Visuals", "Companion In First Person", "Also visible without F5",
            () -> MenuScreen.onOff(Decor.firstPerson), d -> Decor.firstPerson = !Decor.firstPerson);
        m.add("Visuals", "Astrolabe", "Rotating rings behind your back (F5)",
            () -> MenuScreen.onOff(Decor.astrolabe), d -> Decor.astrolabe = !Decor.astrolabe);
        m.add("Visuals", "Star Crown", "Constellation above your head (F5)",
            () -> MenuScreen.onOff(Decor.crown), d -> Decor.crown = !Decor.crown);
        m.add("Visuals", "Decor Theme Colors", "Paint decorations in the theme color",
            () -> MenuScreen.onOff(Decor.themeColors), d -> Decor.themeColors = !Decor.themeColors);
        m.add("Visuals", "Effect Bloom", "Halo around every Lumen effect",
            () -> MenuScreen.onOff(BloomFx.enabled), d -> BloomFx.enabled = !BloomFx.enabled);
        m.slider("Visuals", "Effect Bloom Power", 20, 250, 10, () -> BloomFx.strength, v -> BloomFx.strength = v, "%");
        m.add("Visuals", "Night Boost", "Brighter glow at night",
            () -> MenuScreen.onOff(BloomFx.nightBoost), d -> BloomFx.nightBoost = !BloomFx.nightBoost);
        m.add("Visuals", "FreeLook", "Hold Left Alt. Off on Hypixel, check your server rules",
            () -> MenuScreen.onOff(FreeLook.enabled), d -> FreeLook.enabled = !FreeLook.enabled);
        m.add("Visuals", "FreeLook Toggle", "Press once instead of holding",
            () -> MenuScreen.onOff(FreeLook.toggleMode), d -> FreeLook.toggleMode = !FreeLook.toggleMode);
        m.add("Visuals", "Reflections", "LMB next, RMB previous. Hotkey: V", () -> Reflections.NAMES[Reflections.mode],
            d -> Reflections.mode = Math.floorMod(Reflections.mode + d, Reflections.NAMES.length));
        m.slider("Visuals", "Reflection Power", 20, 100, 5, () -> Reflections.power, v -> Reflections.power = v, "%");
        m.slider("Visuals", "Reflection Waves", 0, 200, 10, () -> Reflections.waves, v -> Reflections.waves = v, "%");
        m.add("Visuals", "Hide Sky Reflection", "Do not reflect the sky on water or floors", () -> MenuScreen.onOff(Reflections.hideSky), d -> Reflections.hideSky = !Reflections.hideSky);
        m.choice("Visuals", "Reflections", Reflections.NAMES);
        m.add("Visuals", "Motion Blur", "Smooth camera movement", () -> MenuScreen.onOff(MotionBlur.enabled),
            d -> MotionBlur.enabled = !MotionBlur.enabled);
        m.slider("Visuals", "Motion Strength", 10, 40, 5, () -> MotionBlur.percent, v -> MotionBlur.percent = v, "%");
        m.add("Visuals", "World Ambience", "Color grading of the world, HUD stays clean", () -> Ambience.NAMES[Ambience.mode],
            d -> Ambience.mode = Math.floorMod(Ambience.mode + d, Ambience.NAMES.length));
        m.slider("Visuals", "Ambience Strength", 1, 4, 1, () -> Ambience.level, v -> Ambience.level = v, "");
        m.add("Visuals", "Screen Blur", "Smooth blur under inventory, chests and pause", () -> MenuScreen.onOff(Ambience.screenBlur),
            d -> Ambience.screenBlur = !Ambience.screenBlur);
        m.add("Visuals", "Smooth F5", "Camera glides out to third person", () -> MenuScreen.onOff(Ambience.smoothView),
            d -> Ambience.smoothView = !Ambience.smoothView);
        m.slider("Visuals", "Camera Strafe Tilt", 0, 3, 1, () -> Ambience.tilt, v -> Ambience.tilt = v, "°");
        m.add("Visuals", "Bloom", "Glow of bright areas", () -> MenuScreen.onOff(Bloom.enabled),
            d -> Bloom.enabled = !Bloom.enabled);
        m.slider("Visuals", "Bloom Radius", 1, 5, 1, () -> Bloom.radius, v -> Bloom.radius = v, "");
        m.slider("Visuals", "Bloom Power", 1, 5, 1, () -> Bloom.intensity, v -> Bloom.intensity = v, "");
        m.add("Visuals", "Isolated Bloom", "Only mod effects glow, the world stays sharp",
            () -> MenuScreen.onOff(EffectBloom.isolated), d -> EffectBloom.isolated = !EffectBloom.isolated);
        m.slider("Visuals", "Glow Intensity", 1, 5, 1, () -> EffectBloom.intensity, v -> EffectBloom.intensity = v, "");
        m.slider("Visuals", "Glow Spread", 1, 3, 1, () -> EffectBloom.spread, v -> EffectBloom.spread = v, "");
        m.slider("Visuals", "Bloom Threshold", 50, 95, 5, () -> Bloom.threshold, v -> Bloom.threshold = v, "%");
        m.add("Visuals", "FullBright", "See everything in the dark", () -> MenuScreen.onOff(Fullbright.enabled),
            d -> Fullbright.enabled = !Fullbright.enabled);
        m.add("Visuals", "Block Outline", "Color of the selected block frame", () -> Style.COLOR_NAMES[Style.outlineColor],
            d -> Style.outlineColor = Math.floorMod(Style.outlineColor + d, Style.COLOR_NAMES.length));
        m.choice("Visuals", "Block Outline", Style.COLOR_NAMES);
        m.slider("Visuals", "Block Outline Width", 1, 4, 1, () -> Style.outlineWidth, v -> Style.outlineWidth = v, "x");
        m.add("Visuals", "HitColor", "Damage flash color",
            () -> MenuScreen.onOff(HitColor.enabled), d -> HitColor.enabled = !HitColor.enabled);
        m.add("Visuals", "HitColor Tint", "LMB next, RMB previous", () -> HitColor.NAMES[HitColor.color],
            d -> HitColor.color = Math.floorMod(HitColor.color + d, HitColor.NAMES.length));
        m.choice("Visuals", "HitColor Tint", HitColor.NAMES);
        m.slider("Visuals", "HitColor Hue", 0, 360, 5, () -> HitColor.hue, v -> HitColor.hue = v, "°");
        m.slider("Visuals", "HitColor Opacity", 10, 100, 5, () -> HitColor.alpha, v -> HitColor.alpha = v, "%");
        m.add("HUD", "Smooth Chat", "Sliding messages and scroll",
            () -> MenuScreen.onOff(SmoothUi.chat), d -> SmoothUi.chat = !SmoothUi.chat);
        m.add("HUD", "Smooth Tab", "Animated player list",
            () -> MenuScreen.onOff(SmoothUi.tab), d -> SmoothUi.tab = !SmoothUi.tab);
        m.add("HUD", "Damage Numbers", "Floating damage over targets",
            () -> MenuScreen.onOff(DamageNumbers.enabled), d -> DamageNumbers.enabled = !DamageNumbers.enabled);
        m.slider("Visuals", "Totem Scale", 20, 100, 5, () -> TotemAnim.scale, v -> TotemAnim.scale = v, "%");
        m.slider("Visuals", "Totem Speed", 50, 200, 10, () -> TotemAnim.speed, v -> TotemAnim.speed = v, "%");
        m.slider("Visuals", "Totem Spin", 0, 100, 10, () -> TotemAnim.spin, v -> TotemAnim.spin = v, "%");
        m.add("Visuals", "LowFire", "Fire stays below the view", () -> MenuScreen.onOff(Features.lowFire),
            d -> Features.lowFire = !Features.lowFire);
        m.add("Visuals", "LowShield", "Shield stays below the view", () -> MenuScreen.onOff(Features.lowShield),
            d -> Features.lowShield = !Features.lowShield);
        m.add("Visuals", "NoHurtTilt", "No camera shake on damage", () -> MenuScreen.onOff(Features.noHurtTilt),
            d -> Features.noHurtTilt = !Features.noHurtTilt);
        m.add("Visuals", "Sky Preset", "LMB next, RMB previous. 12 procedural skies", () -> Sky.NAMES[Sky.preset],
            d -> Sky.changePreset(d));
        m.add("Visuals", "Sky Color Flow", "Sky and fog colors flow smoothly", () -> MenuScreen.onOff(Sky.smooth),
            d -> Sky.smooth = !Sky.smooth);
        m.slider("Visuals", "Sky Flow Speed", 5, 100, 5, () -> Math.round(Sky.transitionSpeed * 100),
            v -> Sky.transitionSpeed = v / 100f, "%");
        m.slider("Visuals", "Sky Saturation", 0, 100, 5, () -> Sky.depth, v -> Sky.depth = v, "%");
        m.slider("Visuals", "Sky Brightness", 20, 100, 5, () -> Math.round(Sky.brightness * 100),
            v -> Sky.setBrightness(v / 100f), "%");
        m.slider("Visuals", "Sky Top Color", 0, 360, 5, () -> Sky.customTop, v -> Sky.customTop = v, "°");
        m.slider("Visuals", "Sky Middle Color", 0, 360, 5, () -> Sky.customMid, v -> Sky.customMid = v, "°");
        m.slider("Visuals", "Sky Horizon Color", 0, 360, 5, () -> Sky.customHorizon, v -> Sky.customHorizon = v, "°");
        m.slider("Visuals", "Sky Rotation", 0, 100, 5, () -> SunsetSky.rotation, v -> SunsetSky.rotation = v, "%");
        m.slider("Visuals", "Sky Horizon", -40, 40, 5, () -> SunsetSky.horizon, v -> SunsetSky.horizon = v, "%");
        m.add("Visuals", "Sky Shimmer", "Sky and colors breathe", () -> MenuScreen.onOff(SunsetSky.shimmer),
            d -> SunsetSky.shimmer = !SunsetSky.shimmer);
        m.add("Visuals", "Time Changer", "Time of day, only on your screen", () -> TimeChanger.NAMES[TimeChanger.mode],
            d -> TimeChanger.mode = Math.floorMod(TimeChanger.mode + d, TimeChanger.NAMES.length));
        m.slider("Visuals", "Stars", 0, 100, 5, () -> Math.round(Sky.stars * 100),
            v -> Sky.stars = v / 100f, "%");
        m.add("Visuals", "DeepSky", "Nebula and star layers", () -> MenuScreen.onOff(DeepSky.enabled),
            d -> DeepSky.enabled = !DeepSky.enabled);
        m.add("Visuals", "DeepSky Palette", "LMB next, RMB previous", () -> DeepSky.NAMES[DeepSky.palette],
            d -> DeepSky.palette = Math.floorMod(DeepSky.palette + d, DeepSky.NAMES.length));
        m.slider("Visuals", "DeepSky Power", 20, 100, 10, () -> DeepSky.power, v -> DeepSky.power = v, "%");
        m.add("Visuals", "Aurora", "Waves in the sky", () -> MenuScreen.onOff(Aurora.enabled),
            d -> Aurora.enabled = !Aurora.enabled);
        m.add("Visuals", "Aurora Night Only", "Only at night", () -> MenuScreen.onOff(Aurora.onlyNight),
            d -> Aurora.onlyNight = !Aurora.onlyNight);
        m.add("Visuals", "Sky Fog Sync", "Fog follows the sky or theme color", () -> MenuScreen.onOff(Fog.sync),
            d -> Fog.sync = !Fog.sync);
        m.add("Visuals", "Fog", "Atmospheric fog color", () -> Fog.NAMES[Fog.preset],
            d -> Fog.preset = Math.floorMod(Fog.preset + d, Fog.NAMES.length));
        m.slider("Visuals", "Fog Start", 0, 128, 4, () -> Fog.start, v -> Fog.start = v, "");
        m.slider("Visuals", "Fog End", 16, 256, 8, () -> Fog.end, v -> Fog.end = v, "");
        m.slider("Visuals", "Fog Density", 1, 10, 1, () -> Fog.level, v -> Fog.level = v, "");
        m.slider("Visuals", "Fog Hue", 0, 360, 5, () -> Fog.hue, v -> Fog.hue = v, "°");
        m.slider("Visuals", "Fog Saturation", 0, 100, 5, () -> Fog.saturation, v -> Fog.saturation = v, "%");
        m.slider("Visuals", "Fog Brightness", 0, 100, 5, () -> Fog.value, v -> Fog.value = v, "%");
        m.add("Visuals", "Weapon Glow", "Neon rim around the held item",
            () -> MenuScreen.onOff(WeaponGlow.items), d -> WeaponGlow.items = !WeaponGlow.items);
        m.add("Visuals", "Weapon Glow Color", "Custom, theme, gradient or rainbow", () -> WeaponGlow.MODES[WeaponGlow.mode],
            d -> WeaponGlow.mode = Math.floorMod(WeaponGlow.mode + d, WeaponGlow.MODES.length));
        m.slider("Visuals", "Weapon Glow Hue", 0, 360, 5, () -> WeaponGlow.hue, v -> WeaponGlow.hue = v, "°");
        m.slider("Visuals", "Weapon Glow Hue 2", 0, 360, 5, () -> WeaponGlow.hue2, v -> WeaponGlow.hue2 = v, "°");
        m.slider("Visuals", "Weapon Glow Power", 40, 200, 10, () -> WeaponGlow.power, v -> WeaponGlow.power = v, "%");
        m.add("Visuals", "Weapon Sparkles", "Twinkling stars around the blade",
            () -> MenuScreen.onOff(WeaponGlow.sparkles), d -> WeaponGlow.sparkles = !WeaponGlow.sparkles);
        m.add("Visuals", "Ghost Chams", "Translucent weapon with a bright outline",
            () -> MenuScreen.onOff(WeaponGlow.ghost), d -> WeaponGlow.ghost = !WeaponGlow.ghost);
        m.slider("Visuals", "Ghost Opacity", 10, 80, 5, () -> WeaponGlow.ghostAlpha, v -> WeaponGlow.ghostAlpha = v, "%");
        m.choice("Visuals", "Weapon Glow Color", WeaponGlow.MODES);
        m.add("Visuals", "HandGlow", "Neon outline around your hands", () -> MenuScreen.onOff(HandGlow.enabled),
            d -> HandGlow.enabled = !HandGlow.enabled);
        m.add("Visuals", "SwordTrail", "Arc while swinging", () -> MenuScreen.onOff(SwordTrail.enabled),
            d -> SwordTrail.enabled = !SwordTrail.enabled);
        m.add("Visuals", "Trail Style", "LMB next, RMB previous", () -> SwordTrail.STYLE_NAMES[SwordTrail.style],
            d -> SwordTrail.style = Math.floorMod(SwordTrail.style + d, SwordTrail.STYLE_NAMES.length));
        m.add("Visuals", "SlashTrail", "Glowing hit arc", () -> MenuScreen.onOff(SlashTrail.enabled),
            d -> SlashTrail.enabled = !SlashTrail.enabled);
        m.add("Visuals", "Soft Glow", "Glowing particles and rings", () -> MenuScreen.onOff(Glow.enabled),
            d -> Glow.enabled = !Glow.enabled);
        m.slider("Visuals", "Glow Power", 40, 200, 10, () -> Glow.power, v -> Glow.power = v, "%");
        m.add("Visuals", "Glow Flow", "Particles, rings, wings", () -> Glow.FLOW_NAMES[Glow.flow],
            d -> Glow.flow = Math.floorMod(Glow.flow + d, 3));
        m.add("Visuals", "Stretch Preset", "LMB next, RMB previous", Polish::presetName, Polish::preset);
        m.slider("Visuals", "Stretch Width", 100, 160, 1, () -> Polish.stretchX, v -> Polish.stretchX = v, "%");
        m.slider("Visuals", "Stretch Height", 100, 160, 1, () -> Polish.stretchY, v -> Polish.stretchY = v, "%");

        m.add("Visuals", "Sword", "Custom weapon models", () -> MenuScreen.onOff(Sword.enabled),
            d -> Sword.enabled = !Sword.enabled);
        m.slider("Visuals", "Sword Left-Right", -20, 20, 1, () -> Sword.x, v -> Sword.x = v, "");
        m.slider("Visuals", "Sword Up-Down", -20, 20, 1, () -> Sword.y, v -> Sword.y = v, "");
        m.slider("Visuals", "Sword Near-Far", -20, 20, 1, () -> Sword.z, v -> Sword.z = v, "");
        m.slider("Visuals", "Sword Size", 50, 200, 5, () -> Sword.size, v -> Sword.size = v, "%");
        m.slider("Visuals", "Sword Pitch", -180, 180, 5, () -> Sword.rotX, v -> Sword.rotX = v, "°");
        m.slider("Visuals", "Sword Yaw", -180, 180, 5, () -> Sword.rotY, v -> Sword.rotY = v, "°");
        m.slider("Visuals", "Sword Roll", -180, 180, 5, () -> Sword.rotZ, v -> Sword.rotZ = v, "°");
        m.add("Visuals", "Model: Sword", "LMB next, RMB previous", MenuVisuals::swordName, MenuVisuals::nextSword);
        for (int i = 1; i < Models.KINDS.length; i++) {
            int kind = i;
            m.add("Visuals", "Model: " + Lang.en(Models.KINDS[kind]), "LMB next, RMB previous",
                () -> Models.NAMES[kind][Models.chosen[kind]],
                d -> Models.chosen[kind] = Math.floorMod(Models.chosen[kind] + d, Models.NAMES[kind].length));
        }
        m.add("Visuals", "Weapon Skin", "Not needed for PvP swords", () -> Models.SKIN_NAMES[Models.skin],
            d -> Models.skin = Math.floorMod(Models.skin + d, Models.SKIN_NAMES.length));
        m.add("Visuals", "Sword Pose", "Ready-made positions", Sword::poseName, Sword::pose);
        m.add("Visuals", "Sword Reset", "Back to defaults", () -> "RESET", d -> Sword.reset());
        m.add("Visuals", "Color Preset", "LMB next, RMB previous. Applies to the whole set",
            EquipmentColorizer::presetName, EquipmentColorizer::cycleQuickPreset);
        m.choice("Visuals", "Color Preset", EquipmentColorizer.PRESET_NAMES);
        m.add("Visuals", "Open Color Editor", "Live recolor for swords, tools, armor, elytra and totems",
            () -> "OPEN", d -> net.minecraft.client.MinecraftClient.getInstance()
                .setScreen(new EquipmentColorizerScreen(true)));

        for (int i = 0; i < ToolAnim.KINDS.length; i++) {
            int kind = i;
            m.add("Visuals", "SwingAnimation: " + Lang.en(ToolAnim.KINDS[kind]), "LMB next, RMB previous",
                () -> ToolAnim.SWING_NAMES[ToolAnim.swing[kind]],
                d -> ToolAnim.swing[kind] = Math.floorMod(ToolAnim.swing[kind] + d, ToolAnim.SWING_NAMES.length));
        }
        m.add("Visuals", "Block Animation", "Hold RMB with a sword, visual only", () -> ToolAnim.BLOCK_NAMES[ToolAnim.block],
            d -> ToolAnim.block = Math.floorMod(ToolAnim.block + d, ToolAnim.BLOCK_NAMES.length));
        m.add("Visuals", "Swing in F5", "Your swing and block in third person", () -> MenuScreen.onOff(ToolAnim.thirdPerson),
            d -> ToolAnim.thirdPerson = !ToolAnim.thirdPerson);
        m.add("Visuals", "Hit Bubble", "Sphere and flash where your sword lands", () -> MenuScreen.onOff(HitFx.bubble),
            d -> HitFx.bubble = !HitFx.bubble);
        m.slider("Visuals", "Hit Punch", 0, 3, 1, () -> HitFx.punch, v -> HitFx.punch = v, "");
        m.add("Visuals", "Dynamic Light", "Held light sources light up the world around you",
            () -> MenuScreen.onOff(DynamicLight.enabled), d -> DynamicLight.enabled = !DynamicLight.enabled);
        m.slider("Visuals", "Light Radius", 8, 12, 1, () -> DynamicLight.radius, v -> DynamicLight.radius = v, " blocks");
        m.slider("Visuals", "Light Strength", 40, 200, 10, () -> DynamicLight.strength, v -> DynamicLight.strength = v, "%");
        m.add("Visuals", "Aura Light", "Theme-colored light under your feet",
            () -> MenuScreen.onOff(DynamicLight.aura), d -> DynamicLight.aura = !DynamicLight.aura);
        m.add("Visuals", "Ground Glow", "Jump circles and hit bubbles light the ground",
            () -> MenuScreen.onOff(DynamicLight.ground), d -> DynamicLight.ground = !DynamicLight.ground);
        m.add("Visuals", "Jump Runes", "Runic layers and sparks on jump circles", () -> MenuScreen.onOff(JumpWave.runes),
            d -> JumpWave.runes = !JumpWave.runes);
        m.add("Visuals", "Jump Echo", "Second ring rising above the ground", () -> MenuScreen.onOff(JumpWave.echo),
            d -> JumpWave.echo = !JumpWave.echo);
        m.add("Visuals", "Hitbox Customizer", "Neon hitboxes instead of white lines (F3+B)", () -> MenuScreen.onOff(Hitboxes.enabled),
            d -> Hitboxes.enabled = !Hitboxes.enabled);
        m.add("Visuals", "Hitbox Always", "Show without F3+B", () -> MenuScreen.onOff(Hitboxes.always),
            d -> Hitboxes.always = !Hitboxes.always);
        m.add("Visuals", "Hitbox Style", "Corners or full outline", () -> Hitboxes.STYLES[Hitboxes.style],
            d -> Hitboxes.style = Math.floorMod(Hitboxes.style + d, Hitboxes.STYLES.length));
        m.add("Visuals", "Hitbox Color", "Theme or fixed", () -> Hitboxes.COLORS[Hitboxes.color],
            d -> Hitboxes.color = Math.floorMod(Hitboxes.color + d, Hitboxes.COLORS.length));
        m.slider("Visuals", "Hitbox Width", 1, 5, 1, () -> Hitboxes.thickness, v -> Hitboxes.thickness = v, "");
        m.add("Visuals", "Item Physics", "Dropped items lie flat", () -> MenuScreen.onOff(Pvp.itemPhysics),
            d -> Pvp.itemPhysics = !Pvp.itemPhysics);
        m.add("Visuals", "Item Highlighter", "Frames for totem, apples, pearl, chorus", () -> MenuScreen.onOff(SlotMarks.highlight),
            d -> SlotMarks.highlight = !SlotMarks.highlight);
        m.add("Visuals", "Item Cooldown Text", "Seconds on the icon", () -> MenuScreen.onOff(SlotMarks.seconds),
            d -> SlotMarks.seconds = !SlotMarks.seconds);
        m.slider("Visuals", "Swing Strength", 30, 200, 10, () -> ToolAnim.strength, v -> ToolAnim.strength = v, "%");
        m.slider("Visuals", "Swing Speed", 100, 250, 10, () -> ToolAnim.speed, v -> ToolAnim.speed = v, "%");
        m.slider("Visuals", "Swing Curve", 50, 200, 10, () -> ToolAnim.curve, v -> ToolAnim.curve = v, "%");
        m.add("Visuals", "Swing Sway", "Item lags behind camera turns", () -> MenuScreen.onOff(ToolAnim.sway),
            d -> ToolAnim.sway = !ToolAnim.sway);
        m.slider("Visuals", "Swing Sway Power", 20, 200, 10, () -> ToolAnim.swayPower, v -> ToolAnim.swayPower = v, "%");
        m.slider("Visuals", "Swing Lunge", 0, 250, 10, () -> ToolAnim.lunge, v -> ToolAnim.lunge = v, "%");
        m.slider("Visuals", "Swing Twist", -45, 45, 5, () -> ToolAnim.twist, v -> ToolAnim.twist = v, "°");

        m.add("Visuals", "Cape", "Only you can see it", () -> Capes.NAMES[Capes.cape],
            d -> Capes.cape = Math.floorMod(Capes.cape + d, Capes.NAMES.length));
        m.add("Visuals", "Skin", "Only you can see it", () -> Skins.NAMES[Skins.skin], d -> {
            Skins.skin = Math.floorMod(Skins.skin + d, Skins.NAMES.length);
            Skins.reload();
        });
        m.add("Visuals", "Body Shape", "Stretch yourself (F5)", () -> Skins.SHAPES[Skins.shape],
            d -> Skins.shape = Math.floorMod(Skins.shape + d, Skins.SHAPES.length));
        m.add("Visuals", "Wings", "Visible in third person (F5)", () -> Wings.STYLES[Wings.style],
            d -> Wings.style = Math.floorMod(Wings.style + d, Wings.STYLES.length));
        m.add("Visuals", "Wing Color", "Gradient", () -> Wings.COLOR_NAMES[Wings.color],
            d -> Wings.color = Math.floorMod(Wings.color + d, Wings.COLOR_NAMES.length));
        m.add("Visuals", "Wing Animation", "LMB next, RMB previous", () -> Wings.ANIMATIONS[Wings.animation],
            d -> Wings.animation = Math.floorMod(Wings.animation + d, Wings.ANIMATIONS.length));
        m.slider("Visuals", "Wing Size", 60, 160, 5, () -> Wings.size, v -> Wings.size = v, "%");
        m.add("Visuals", "Wing Glow", "Soft halo", () -> MenuScreen.onOff(Wings.glow), d -> Wings.glow = !Wings.glow);
        m.add("Visuals", "Wing Sparks", "Fall from the feathers", () -> MenuScreen.onOff(Wings.sparks),
            d -> Wings.sparks = !Wings.sparks);
        m.add("Visuals", "Hat", "Visible in third person (F5)", () -> MenuScreen.onOff(Cosmetics.hat),
            d -> Cosmetics.hat = !Cosmetics.hat);
        m.add("Visuals", "Hat Style", "LMB next, RMB previous", () -> Cosmetics.HAT_NAMES[Cosmetics.hatStyle],
            d -> Cosmetics.hatStyle = Math.floorMod(Cosmetics.hatStyle + d, Cosmetics.HAT_NAMES.length));
        m.add("Visuals", "Halo", "Visible in third person (F5)", () -> MenuScreen.onOff(Cosmetics.halo),
            d -> Cosmetics.halo = !Cosmetics.halo);
        m.add("Visuals", "Armor Color Preset", "LMB next, RMB previous. Applies to the whole set",
            EquipmentColorizer::presetName, EquipmentColorizer::cycleQuickPreset);
        m.choice("Visuals", "Armor Color Preset", EquipmentColorizer.PRESET_NAMES);
        m.add("Visuals", "Armor Color Editor", "Live recolor for swords, tools, armor, elytra and totems",
            () -> "OPEN", d -> net.minecraft.client.MinecraftClient.getInstance()
                .setScreen(new EquipmentColorizerScreen(true)));
        m.add("Visuals", "Halo Style", "LMB next, RMB previous", () -> Cosmetics.HALO_NAMES[Cosmetics.haloStyle],
            d -> Cosmetics.haloStyle = Math.floorMod(Cosmetics.haloStyle + d, Cosmetics.HALO_NAMES.length));
        m.add("Visuals", "Kill Effect", "LMB next, RMB previous", () -> Cosmetics.KILL_NAMES[Cosmetics.killEffect],
            d -> Cosmetics.killEffect = Math.floorMod(Cosmetics.killEffect + d, Cosmetics.KILL_NAMES.length));
        m.add("Visuals", "Weather", "Particles around you", () -> Cosmetics.WEATHER_NAMES[Cosmetics.weather],
            d -> Cosmetics.weather = Math.floorMod(Cosmetics.weather + d, Cosmetics.WEATHER_NAMES.length));
        m.add("Visuals", "Ground Ring", "Rotating rings at your feet", () -> MenuScreen.onOff(Effects.aura),
            d -> Effects.aura = !Effects.aura);
        m.add("Visuals", "Ambient Cubes", "Float around you", () -> MenuScreen.onOff(Ambient.cubes),
            d -> Ambient.cubes = !Ambient.cubes);
        m.add("Visuals", "Rainbow Circle", "Shifting colors", () -> MenuScreen.onOff(Ambient.circle),
            d -> Ambient.circle = !Ambient.circle);
        m.add("Visuals", "Landing Ring", "After a fall", () -> MenuScreen.onOff(Cosmetics.landing),
            d -> Cosmetics.landing = !Cosmetics.landing);
        m.add("Visuals", "Trail", "Visible in third person (F5)", () -> Trail.STYLES[Trail.style],
            d -> Trail.style = Math.floorMod(Trail.style + d, Trail.STYLES.length));
        m.add("Visuals", "Trail Sparks", "Ribbon style only", () -> MenuScreen.onOff(Trail.sparks),
            d -> Trail.sparks = !Trail.sparks);
        m.add("Visuals", "Trail Color", "LMB next, RMB previous", () -> Trail.COLORS[Trail.color],
            d -> Trail.color = Math.floorMod(Trail.color + d, Trail.COLORS.length));
        m.slider("Visuals", "Trail Hue 1", 0, 360, 5, () -> Trail.hue, v -> Trail.hue = v, "°");
        m.slider("Visuals", "Trail Hue 2", 0, 360, 5, () -> Trail.hue2, v -> Trail.hue2 = v, "°");
        m.slider("Visuals", "Trail Length", 300, 2000, 100, () -> Trail.length, v -> Trail.length = v, " ms");
        m.slider("Visuals", "Trail Width", 50, 200, 10, () -> Trail.width, v -> Trail.width = v, "%");
        m.slider("Visuals", "Trail Animation", 0, 200, 10, () -> Trail.speed, v -> Trail.speed = v, "%");

        String[] hands = {"Main Hand", "Offhand"};
        for (int i = 0; i < 2; i++) {
            int hand = i;
            m.slider("Visuals", hands[i] + " Size", 30, 150, 5, () -> ViewModel.SIZE[hand],
                v -> ViewModel.SIZE[hand] = v, "%");
            m.slider("Visuals", hands[i] + " X", -20, 20, 1, () -> ViewModel.X[hand], v -> ViewModel.X[hand] = v, "");
            m.slider("Visuals", hands[i] + " Y", -20, 20, 1, () -> ViewModel.Y[hand], v -> ViewModel.Y[hand] = v, "");
            m.slider("Visuals", hands[i] + " Z", -20, 20, 1, () -> ViewModel.Z[hand], v -> ViewModel.Z[hand] = v, "");
        }
        m.add("Visuals", "Eating Animation", "Smaller and smoother food and potions",
            () -> MenuScreen.onOff(ViewModel.eating), d -> ViewModel.eating = !ViewModel.eating);
        m.slider("Visuals", "Eating Size", 30, 120, 5, () -> ViewModel.eatSize, v -> ViewModel.eatSize = v, "%");
        m.slider("Visuals", "Eating X", -20, 20, 1, () -> ViewModel.eatX, v -> ViewModel.eatX = v, "");
        m.slider("Visuals", "Eating Y", -20, 20, 1, () -> ViewModel.eatY, v -> ViewModel.eatY = v, "");
        m.slider("Visuals", "Eating Z", -20, 20, 1, () -> ViewModel.eatZ, v -> ViewModel.eatZ = v, "");
        m.slider("Visuals", "Eating Bob", 0, 100, 10, () -> ViewModel.eatBob, v -> ViewModel.eatBob = v, "%");
        m.add("Visuals", "Hands Reset", "Default hand positions", () -> "RESET", d -> ViewModel.reset());

        SunsetSky.scan();
        m.choice("Visuals", "Sky Preset", Sky.NAMES);
        m.choice("Visuals", "Time Changer", TimeChanger.NAMES);
        m.choice("Visuals", "DeepSky Palette", DeepSky.NAMES);
        m.choice("Visuals", "Fog", Fog.NAMES);
        m.choice("Visuals", "Trail Style", SwordTrail.STYLE_NAMES);
        m.choice("Visuals", "Glow Flow", Glow.FLOW_NAMES);
        m.choice("Visuals", "Weapon Skin", Models.SKIN_NAMES);
        m.choice("Visuals", "Cape", Capes.NAMES);
        m.choice("Visuals", "Skin", Skins.NAMES);
        m.choice("Visuals", "Body Shape", Skins.SHAPES);
        m.choice("Visuals", "Wings", Wings.STYLES);
        m.choice("Visuals", "Wing Color", Wings.COLOR_NAMES);
        m.choice("Visuals", "World Ambience", Ambience.NAMES);
        m.choice("Visuals", "Block Animation", ToolAnim.BLOCK_NAMES);
        m.choice("Visuals", "Wing Animation", Wings.ANIMATIONS);
        m.choice("Visuals", "Hat Style", Cosmetics.HAT_NAMES);
        m.choice("Visuals", "Halo Style", Cosmetics.HALO_NAMES);
        m.choice("Visuals", "Kill Effect", Cosmetics.KILL_NAMES);
        m.choice("Visuals", "Weather", Cosmetics.WEATHER_NAMES);
        m.choice("Visuals", "Trail", Trail.STYLES);
        m.choice("Visuals", "Trail Color", Trail.COLORS);
    }

    private static String swordName() {
        return Models.pvp > 0 ? "PvP: " + Models.PVP_NAMES[Models.pvp] : Models.NAMES[0][Models.chosen[0]];
    }

    private static void nextSword(int direction) {
        int plain = Models.NAMES[0].length;
        int total = plain + Models.PVP_NAMES.length - 1; // без пункта «Выкл»
        int now = Models.pvp > 0 ? plain + Models.pvp - 1 : Models.chosen[0];
        int next = Math.floorMod(now + direction, total);
        Models.pvp = next < plain ? 0 : next - plain + 1;
        Models.chosen[0] = next < plain ? next : 0;
    }
}
