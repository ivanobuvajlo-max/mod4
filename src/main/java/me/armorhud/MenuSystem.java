package me.armorhud;

import net.minecraft.client.MinecraftClient;

/** Регистрация модулей вкладок HUD, Music и Settings. */
final class MenuSystem {
    private MenuSystem() {
    }

    static void hud(MenuScreen m) {
        m.add("HUD", "Armor", "Durability in the corner", () -> MenuScreen.onOff(Config.armor),
            d -> Config.armor = !Config.armor);
        m.add("HUD", "Health", "HP as numbers", () -> MenuScreen.onOff(Config.health),
            d -> Config.health = !Config.health);
        m.add("HUD", "Game Version", "Small label", () -> MenuScreen.onOff(Config.version),
            d -> Config.version = !Config.version);
        m.add("HUD", "FPS", "Frames per second", () -> MenuScreen.onOff(Config.fps), d -> Config.fps = !Config.fps);
        m.add("HUD", "HUD Layout", "Drag and drop", () -> "OPEN", d -> {
            if (MinecraftClient.getInstance().player != null) {
                MinecraftClient.getInstance().setScreen(new HudEditorScreen());
            }
        });
        m.add("HUD", "Reset HUD", "Default positions", () -> "RESET", d -> HudDrag.reset());
        m.add("HUD", "Watermark", "Lumen, FPS, ping and server", () -> MenuScreen.onOff(Watermark.enabled),
            d -> Watermark.enabled = !Watermark.enabled);
        m.add("HUD", "Compact Watermark", "Without the server address", () -> MenuScreen.onOff(Watermark.compact),
            d -> Watermark.compact = !Watermark.compact);
        m.add("HUD", "Durability Warning", "Warn at 10%", () -> MenuScreen.onOff(Config.warnings),
            d -> Config.warnings = !Config.warnings);
        m.slider("HUD", "HUD Scale", 70, 150, 5, () -> Style.scale, v -> Style.scale = v, "%");
        HudGroup[] blocks = {HudGroup.WATERMARK, HudGroup.KEYS, HudGroup.TARGET, HudGroup.BARS,
            HudGroup.STATUS, HudGroup.ARMOR};
        String[] blockNames = {"Watermark", "Keystrokes", "TargetHUD", "Glass Bars", "Health Card", "Armor"};
        for (int i = 0; i < blocks.length; i++) {
            HudGroup block = blocks[i];
            m.slider("HUD", "Scale: " + blockNames[i], HudGroup.MIN_SCALE, HudGroup.MAX_SCALE, 5,
                () -> block.scale, v -> block.scale = v, "%");
        }
        m.add("HUD", "Alert: Potions", "Strength, speed, fire resistance, invisibility: 5 s left",
            () -> MenuScreen.onOff(Alerts.potions), d -> Alerts.potions = !Alerts.potions);
        m.add("HUD", "Alert: Armor", "Armor below 20% durability",
            () -> MenuScreen.onOff(Alerts.armor), d -> Alerts.armor = !Alerts.armor);
        m.add("HUD", "Text Color", "LMB next, RMB previous", () -> Style.COLOR_NAMES[Style.textColor],
            d -> Style.textColor = Math.floorMod(Style.textColor + d, 6));
        m.add("HUD", "Info Background", "Under info lines", () -> MenuScreen.onOff(Style.background),
            d -> Style.background = !Style.background);
        m.add("HUD", "Compass", "Strip at the top", () -> MenuScreen.onOff(Polish.compass),
            d -> Polish.compass = !Polish.compass);
        m.add("HUD", "Low Health", "Red screen edges", () -> MenuScreen.onOff(Polish.lowHealth),
            d -> Polish.lowHealth = !Polish.lowHealth);
        m.add("HUD", "Nametag Health", "Above player heads", () -> HudTweaks.HEALTH_NAMES[HudTweaks.health],
            d -> HudTweaks.health = Math.floorMod(HudTweaks.health + d, HudTweaks.HEALTH_NAMES.length));
        m.add("HUD", "Scoreboard", "Show", () -> MenuScreen.onOff(HudTweaks.scoreboard),
            d -> HudTweaks.scoreboard = !HudTweaks.scoreboard);
        m.add("HUD", "Bossbar", "Show", () -> MenuScreen.onOff(HudTweaks.bossbar),
            d -> HudTweaks.bossbar = !HudTweaks.bossbar);
        m.slider("HUD", "Scoreboard X", -300, 100, 5, () -> HudTweaks.scoreX, v -> HudTweaks.scoreX = v, "");
        m.slider("HUD", "Scoreboard Y", -150, 150, 5, () -> HudTweaks.scoreY, v -> HudTweaks.scoreY = v, "");
        m.slider("HUD", "Scoreboard Size", 50, 150, 5, () -> HudTweaks.scoreSize, v -> HudTweaks.scoreSize = v, "%");
        m.slider("HUD", "Bossbar Y", 0, 200, 5, () -> HudTweaks.bossY, v -> HudTweaks.bossY = v, "");
        m.slider("HUD", "Bossbar Size", 50, 150, 5, () -> HudTweaks.bossSize, v -> HudTweaks.bossSize = v, "%");
        m.slider("HUD", "Chat X", 0, 300, 5, () -> HudTweaks.chatX, v -> HudTweaks.chatX = v, "");
        m.slider("HUD", "Chat Y", -200, 30, 5, () -> HudTweaks.chatY, v -> HudTweaks.chatY = v, "");
        m.slider("HUD", "Chat Text Opacity", 10, 100, 5,
            () -> (int) Math.round(MinecraftClient.getInstance().options.getChatOpacity().getValue() * 100),
            v -> {
                var options = MinecraftClient.getInstance().options;
                options.getChatOpacity().setValue(v / 100.0);
                options.write();
            }, "%");
        m.slider("HUD", "Chat Background Opacity", 0, 100, 5,
            () -> (int) Math.round(MinecraftClient.getInstance().options.getTextBackgroundOpacity().getValue() * 100),
            v -> {
                var options = MinecraftClient.getInstance().options;
                options.getTextBackgroundOpacity().setValue(v / 100.0);
                options.write();
            }, "%");
        m.add("HUD", "Hotbar Art", "LMB next, RMB previous", () -> HotbarArt.NAMES[Hotbar.style],
            d -> Hotbar.style = Math.floorMod(Hotbar.style + d, HotbarArt.NAMES.length));
        m.add("HUD", "Hotbar Color", "LMB next, RMB previous", () -> Hotbar.COLOR_NAMES[Hotbar.color],
            d -> Hotbar.color = Math.floorMod(Hotbar.color + d, Hotbar.COLOR_NAMES.length));
        m.add("HUD", "Glass Bars", "Health, armor, hunger and XP", () -> MenuScreen.onOff(GlassBars.enabled),
            d -> GlassBars.enabled = !GlassBars.enabled);
        m.add("HUD", "Inventory Panel", "Three rows on screen", () -> MenuScreen.onOff(InventoryPanel.enabled),
            d -> InventoryPanel.enabled = !InventoryPanel.enabled);
        m.slider("HUD", "Inventory X", 0, 100, 1, () -> InventoryPanel.x, v -> InventoryPanel.x = v, "%");
        m.slider("HUD", "Inventory Y", 0, 100, 1, () -> InventoryPanel.y, v -> InventoryPanel.y = v, "%");
        m.add("HUD", "Keystrokes", "WASD and mouse, CPS", () -> MenuScreen.onOff(Features.keystrokes),
            d -> Features.keystrokes = !Features.keystrokes);
        m.add("HUD", "Counters", "Arrows, totems, food", () -> MenuScreen.onOff(Features.counters),
            d -> Features.counters = !Features.counters);
        m.add("HUD", "Session Time", "How long you play", () -> MenuScreen.onOff(Features.session),
            d -> Features.session = !Features.session);
        m.add("HUD", "Death Point", "Where you died", () -> MenuScreen.onOff(Features.death),
            d -> Features.death = !Features.death);
        m.add("HUD", "Top Plate", "Name, FPS, time", () -> MenuScreen.onOff(Plate.enabled),
            d -> Plate.enabled = !Plate.enabled);
        m.add("HUD", "Session Card", "Time, hits, distance", () -> MenuScreen.onOff(Session.enabled),
            d -> Session.enabled = !Session.enabled);
        m.add("HUD", "Direction", "Where you look", () -> MenuScreen.onOff(Config.direction),
            d -> Config.direction = !Config.direction);
        m.add("HUD", "Nether Coords", "1 to 8 conversion", () -> MenuScreen.onOff(Config.nether),
            d -> Config.nether = !Config.nether);
        m.add("HUD", "Biome", "Where you are", () -> MenuScreen.onOff(Config.biome), d -> Config.biome = !Config.biome);
        m.add("HUD", "Game Time", "Day and hour", () -> MenuScreen.onOff(Config.gameTime),
            d -> Config.gameTime = !Config.gameTime);
        m.add("HUD", "Clock", "Real time", () -> MenuScreen.onOff(Config.clock), d -> Config.clock = !Config.clock);
        m.add("HUD", "Ping", "Server latency", () -> MenuScreen.onOff(Config.ping), d -> Config.ping = !Config.ping);
        m.add("HUD", "Memory", "Used by the game", () -> MenuScreen.onOff(Config.memory),
            d -> Config.memory = !Config.memory);
        m.add("HUD", "Coords", "Player XYZ", () -> MenuScreen.onOff(Config.coords), d -> Config.coords = !Config.coords);
        m.add("HUD", "Effects Panel", "Potion timers", () -> MenuScreen.onOff(Extras.effects),
            d -> Extras.effects = !Extras.effects);
        m.add("HUD", "Saturation", "And food in hand", () -> MenuScreen.onOff(HudExtras.saturation),
            d -> HudExtras.saturation = !HudExtras.saturation);
        m.add("HUD", "Pickup Log", "What entered the inventory", () -> MenuScreen.onOff(HudExtras.pickups),
            d -> HudExtras.pickups = !HudExtras.pickups);
        m.add("HUD", "Cooldowns", "Pearl, shield, chorus and more", () -> MenuScreen.onOff(HudExtras.cooldowns),
            d -> HudExtras.cooldowns = !HudExtras.cooldowns);
        m.add("HUD", "Crosshair", "Custom instead of vanilla", () -> MenuScreen.onOff(Extras.crosshair),
            d -> Extras.crosshair = !Extras.crosshair);
        m.add("HUD", "Attack Indicator", "Cooldown strip", () -> MenuScreen.onOff(Extras.indicator),
            d -> Extras.indicator = !Extras.indicator);
        m.add("HUD", "Crosshair Preset", "LMB next, RMB previous", Crosshair::presetName, Crosshair::preset);
        m.add("HUD", "Crosshair Shape", "LMB next, RMB previous", () -> Crosshair.SHAPES[Extras.shape],
            d -> Extras.shape = Math.floorMod(Extras.shape + d, Crosshair.SHAPES.length));
        m.add("HUD", "Crosshair Color", "LMB next, RMB previous", () -> Crosshair.COLOR_NAMES[Extras.color],
            d -> Extras.color = Math.floorMod(Extras.color + d, Crosshair.COLOR_NAMES.length));
        m.slider("HUD", "Crosshair Size", 1, 12, 1, () -> Extras.size, v -> Extras.size = v, "");
        m.slider("HUD", "Crosshair Gap", 0, 8, 1, () -> Extras.gap, v -> Extras.gap = v, "");
        m.slider("HUD", "Crosshair Thickness", 1, 4, 1, () -> Extras.thickness, v -> Extras.thickness = v, "");
        m.add("HUD", "Red On Target", "When you can hit", () -> MenuScreen.onOff(Style.targetColor),
            d -> Style.targetColor = !Style.targetColor);
        m.choice("HUD", "Nametag Health", HudTweaks.HEALTH_NAMES);
        m.choice("HUD", "Hotbar Art", HotbarArt.NAMES);
        m.choice("HUD", "Hotbar Color", Hotbar.COLOR_NAMES);
        m.choice("HUD", "Text Color", Style.COLOR_NAMES);
        m.choice("HUD", "Crosshair Shape", Crosshair.SHAPES);
        m.choice("HUD", "Crosshair Color", Crosshair.COLOR_NAMES);
    }

    static void music(MenuScreen m) {
        m.add("Music", "Music Player", "Own tracks and search", () -> "OPEN",
            d -> MinecraftClient.getInstance().setScreen(new MusicScreen(m)));
        m.slider("Music", "Music Volume", 0, 100, 5, () -> Music.volume, v -> Music.volume = v, "%");
        m.add("Music", "Shuffle", "Random track order", () -> MenuScreen.onOff(Music.shuffle),
            d -> Music.shuffle = !Music.shuffle);
        m.add("Music", "Repeat", "Loop the current track", () -> MenuScreen.onOff(Music.repeat),
            d -> Music.repeat = !Music.repeat);
        m.add("Music", "Mini HUD", "Now-playing card", () -> MenuScreen.onOff(Music.hudEnabled),
            d -> Music.hudEnabled = !Music.hudEnabled);
        m.slider("Music", "Mini HUD Scale", 70, 150, 5, () -> Music.hudScale, v -> Music.hudScale = v, "%");
        m.slider("Music", "Mini Position X", 0, 100, 1, () -> MiniPlayer.x, v -> MiniPlayer.x = v, "%");
        m.slider("Music", "Mini Position Y", 0, 100, 1, () -> MiniPlayer.y, v -> MiniPlayer.y = v, "%");
        m.add("Music", "Mini Player Window", "Key O, pause on I", () -> "OPEN",
            d -> MinecraftClient.getInstance().setScreen(new MiniPlayerScreen()));
    }

    static void settings(MenuScreen m) {
        m.add("Settings", "AutoSprint", "Sprint without holding the key",
            () -> MenuScreen.onOff(MinecraftClient.getInstance().options.getSprintToggled().getValue()),
            d -> {
                var options = MinecraftClient.getInstance().options;
                options.getSprintToggled().setValue(!options.getSprintToggled().getValue());
                options.write();
            });
        m.add("Settings", "Language", "Russian or English", () -> Lang.russian ? "Русский" : "English",
            d -> Lang.russian = !Lang.russian);
        m.add("Settings", "Menu Style", "Window look", () -> MenuStyle.NAMES[MenuStyle.current],
            d -> MenuStyle.current = Math.floorMod(MenuStyle.current + d, MenuStyle.NAMES.length));
        m.choice("Settings", "Menu Style", MenuStyle.NAMES);
        m.add("Settings", "LiquidGlass", "Glass refraction", () -> MenuScreen.onOff(Liquid.enabled),
            d -> Liquid.enabled = !Liquid.enabled);
        m.add("Settings", "Smooth Font", "Menu and HUD text", () -> MenuScreen.onOff(Fonts.smooth), d -> {
            Fonts.smooth = !Fonts.smooth;
            m.refreshFont();
        });
        m.add("Settings", "Menu Blur", "Frosted background", () -> MenuScreen.onOff(MenuScreen.blur),
            d -> MenuScreen.blur = !MenuScreen.blur);
        m.add("Settings", "Custom Main Menu", "On the title screen", () -> MenuScreen.onOff(MainMenuScreen.enabled),
            d -> {
                MainMenuScreen.enabled = !MainMenuScreen.enabled;
                MainMenuScreen.useVanilla = false;
            });
        m.add("Settings", "UI Sounds", "Glass clicks and menu chimes", () -> MenuScreen.onOff(UiSounds.enabled),
            d -> UiSounds.enabled = !UiSounds.enabled);
        m.slider("Settings", "UI Sound Volume", 10, 100, 5, () -> UiSounds.volume, v -> UiSounds.volume = v, "%");
        m.add("Settings", "Theme", "LMB next, RMB previous", () -> Theme.NAMES[Theme.current],
            d -> Theme.current = Math.floorMod(Theme.current + d, Theme.NAMES.length));
        m.add("Settings", "Profile Manager", "Save and load named setups", () -> "OPEN",
            d -> MinecraftClient.getInstance().setScreen(new ProfilesScreen(m)));
        m.add("Settings", "Profile 1", "LMB load, RMB save", () -> Profiles.status(1), d -> Profiles.click(1, d));
        m.add("Settings", "Profile 2", "LMB load, RMB save", () -> Profiles.status(2), d -> Profiles.click(2, d));
        m.add("Settings", "Profile 3", "LMB load, RMB save", () -> Profiles.status(3), d -> Profiles.click(3, d));
        m.add("Settings", "Export Settings", "Copy to clipboard", SettingsShare::status,
            d -> SettingsShare.copy(MinecraftClient.getInstance()));
        m.add("Settings", "Import Settings", "Read from clipboard", SettingsShare::status,
            d -> SettingsShare.paste(MinecraftClient.getInstance()));
        m.add("Settings", "Boost Stats", "Active boosters", () -> "", d -> { });
        m.add("Settings", "Fast Light", "No smooth light and entity shadows",
            () -> MenuScreen.onOff(Perf.fastLight), d -> Perf.fastLight = !Perf.fastLight);
        m.add("Settings", "Fast Particles", "No collisions, short life",
            () -> MenuScreen.onOff(Perf.fastParticles), d -> Perf.fastParticles = !Perf.fastParticles);
        m.add("Settings", "Memory Cleaner", "Clears caches on world change",
            () -> MenuScreen.onOff(Perf.memoryCleaner), d -> Perf.memoryCleaner = !Perf.memoryCleaner);
        m.add("Settings", "Ultra FPS", "Max speed for weak PCs",
            () -> MenuScreen.onOff(Ultra.enabled), d -> Ultra.toggle());
        m.add("Settings", "Spawn Player Boost", "Crowd optimization, always on in Ultra FPS",
            () -> MenuScreen.onOff(SpawnBoost.on()), d -> SpawnBoost.enabled = !SpawnBoost.enabled);
        m.slider("Settings", "Nearby Player Limit", SpawnBoost.MIN_LIMIT, SpawnBoost.MAX_LIMIT, 5,
            () -> SpawnBoost.limit, v -> SpawnBoost.limit = v, "");
        m.add("Settings", "Spawn Boost Key", "Press to toggle spawn mode, Delete clears",
            () -> m.bindingKey ? "..." : KeyBinds.spawnKeyName(), d -> {
                m.bindingKey = d > 0;
                if (d < 0) {
                    KeyBinds.bindSpawn(null);
                }
                m.setFocused(null); // буква не должна попасть в поиск
            });
        m.add("Settings", "Fast World Render", "Leaves, far smoke and fluid animation, on in Ultra FPS",
            () -> MenuScreen.onOff(WorldBoost.on()), d -> WorldBoost.enabled = !WorldBoost.enabled);
        m.add("Settings", "Entity Boost", "Skips distant and crowded entities",
            () -> MenuScreen.onOff(EntityBoost.enabled), d -> EntityBoost.enabled = !EntityBoost.enabled);
        m.add("Settings", "Entity Shadows Off", "While the boost is on",
            () -> MenuScreen.onOff(EntityBoost.noShadows), d -> EntityBoost.noShadows = !EntityBoost.noShadows);
        m.slider("Settings", "Entity Distance", 16, 64, 4, () -> EntityBoost.distance, v -> EntityBoost.distance = v, " blocks");
        m.slider("Settings", "Entity Limit", 20, 150, 10, () -> EntityBoost.limit, v -> EntityBoost.limit = v, "");
        m.add("Settings", "Block Entity Boost", "Skips far chests, signs and frames",
            () -> MenuScreen.onOff(RenderBoost.blockEntities), d -> RenderBoost.blockEntities = !RenderBoost.blockEntities);
        m.slider("Settings", "Sign and Chest Distance", 16, 64, 4, () -> RenderBoost.distance, v -> RenderBoost.distance = v, " blocks");
        m.add("Settings", "No Enchant Glint", "Items and armor without shimmer",
            () -> MenuScreen.onOff(RenderBoost.noGlint), d -> RenderBoost.noGlint = !RenderBoost.noGlint);
        m.add("Settings", "No Weather and Portal FX", "No rain, snow, portal and blast particles",
            () -> MenuScreen.onOff(RenderBoost.noParticles), d -> RenderBoost.noParticles = !RenderBoost.noParticles);
        m.add("Settings", "Simple Fire and Water", "Low fire, no underwater overlay",
            () -> MenuScreen.onOff(RenderBoost.simpleFire), d -> RenderBoost.simpleFire = !RenderBoost.simpleFire);
        m.add("Settings", "FPS Boost", "LMB stronger, RMB weaker", () -> Boost.NAMES[Boost.level()],
            d -> Boost.cycle(MinecraftClient.getInstance(), d));
        m.add("Settings", "Smart FPS", "Adjusts view distance itself", () -> MenuScreen.onOff(Boost.smart),
            d -> Boost.toggleSmart(MinecraftClient.getInstance()));
        m.slider("Settings", "Target FPS", 30, 144, 1, () -> Boost.target, v -> Boost.target = v, "");
        m.add("Settings", "Lite Effects", "No shadows, fewer lines", () -> Polish.LITE_NAMES[Polish.liteMode],
            d -> Polish.liteMode = Math.floorMod(Polish.liteMode + d, 3));
        m.add("Settings", "Smooth Zoom", "Wheel changes the power", () -> MenuScreen.onOff(Extras.smoothZoom),
            d -> Extras.smoothZoom = !Extras.smoothZoom);
        m.slider("Settings", "Zoom Power", 2, 10, 1, () -> Extras.zoomPower, v -> Extras.zoomPower = v, "x");
        m.add("Settings", "Notifications", "On toggle", () -> MenuScreen.onOff(Notifications.enabled),
            d -> Notifications.enabled = !Notifications.enabled);
        for (int i = 0; i < Packs.CATS.length; i++) {
            int cat = i;
            m.add("Settings", Lang.en(Packs.CATS[i]) + " Pack", "", () -> Packs.name(cat), d -> Packs.cycle(cat, d));
            m.choice("Settings", Lang.en(Packs.CATS[i]) + " Pack", Packs.options(cat));
        }
        m.add("Settings", "Presets", "Ready-made setups", () -> "Select", d -> {
            if (d >= 0) { // ПКМ передаёт -1 и раньше молча включал последний пресет
                Presets.apply(d);
            }
        });
        m.choice("Settings", "Presets", Presets.NAMES);
        m.choice("Settings", "Theme", Theme.NAMES);
        m.add("Settings", "Effect Palette", "Colors of hit sparks, circles, trails and ESP",
            () -> me.armorhud.core.ThemeEngine.preset().title, d -> me.armorhud.core.ThemeEngine.step(d));
        m.choice("Settings", "Lite Effects", Polish.LITE_NAMES);
    }
}
