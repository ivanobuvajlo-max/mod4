package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;

/** Пункты меню: раздел -> пункт -> отдельное окно с настройками. */
final class MenuGroups {
    static final int HEIGHT = 34, ROW = HEIGHT + 4;

    /** toggle — настройка, выключатель которой виден прямо на карточке (или null). */
    record Group(String tab, String title, String toggle, List<MenuScreen.Module> modules) {}

    // Раздел, название, главный выключатель, настройки. "Abc*" — по началу имени, "*Abc" — по концу.
    private static final String[][] LAYOUT = {
        {"Combat", "Combat Focus", "Combat Focus", "Combat Focus"},
        {"Combat", "Target ESP", "TargetESP", "TargetESP", "ESP *"},
        {"Combat", "Player Glow", "", "PlayerGlow", "Glow *"},
        {"Combat", "Target HUD", "TargetHUD", "TargetHUD"},
        {"Combat", "Hit Effects", "Hitmarker", "Hitmarker", "Hit Sound", "Kill Sound", "Sound *"},

        {"Visuals", "HitColor", "HitColor", "HitColor", "HitColor *"},
        {"Visuals", "Totem", "", "Totem *"},
        {"Visuals", "Reflections", "", "Reflections", "Reflection *"},
        {"Visuals", "Glow and Bloom", "Effect Bloom", "Effect Bloom*", "Night Boost", "Soft Glow", "Glow Power",
            "Glow Flow", "Bloom*"},
        {"Visuals", "Wings", "", "Wings", "Wing *"},
        {"Visuals", "Companions and Decor", "", "Companion*", "Rim *", "Astrolabe", "Star Crown", "Decor *"},
        {"Visuals", "Cosmetics", "", "Cape", "Skin", "Body Shape", "Hat", "Hat Style", "Halo", "Halo Style",
            "Armor Color Editor", "Armor Color Preset"},
        {"Visuals", "Sword and Tools", "", "Sword", "Sword *", "Model: *", "Weapon Skin", "Weapon *",
            "HandGlow", "Ghost *", "Color Preset", "Open Color Editor"},
        {"Visuals", "Swing Animations", "", "SwingAnimation: *", "Swing *"},
        {"Visuals", "Hands and Food", "", "Main Hand *", "Offhand *", "Eating *", "Hands Reset"},
        {"Visuals", "Sword Effects", "SwordTrail", "SwordTrail", "Trail Style", "SlashTrail", "HandGlow"},
        {"Visuals", "Player Trail", "", "Trail", "Trail Sparks", "Trail Color", "Trail Hue*", "Trail Length", "Trail Width",
            "Trail Animation"},
        {"Visuals", "Sky", "", "Sky Preset", "Sky *", "Time Changer", "Stars", "DeepSky*", "Aurora*",
            "Hide Sky Reflection"},
        {"Visuals", "Fog", "Fog", "Fog", "Fog *"},
        {"Visuals", "World Effects", "", "Kill Effect", "Weather", "Ground Ring", "Ambient Cubes",
            "Rainbow Circle", "Landing Ring"},
        {"Visuals", "Dynamic Light", "Dynamic Light", "Dynamic Light", "Light *", "Aura Light", "Ground Glow"},
        {"Visuals", "Jump Circles", "JumpCircles", "JumpCircles", "Jump *"},
        {"Visuals", "Camera", "FreeLook", "FreeLook*", "Motion *", "NoHurtTilt", "Stretch *"},
        {"Visuals", "View Tweaks", "", "FullBright", "Block Outline*", "LowFire", "LowShield"},

        {"Particles", "Hit Particles", "HitParticles", "HitParticles", "Particle Style", "Particle Color", "Spark Count",
            "Hit Stars",            "Hit Bubble", "Bubble Size"},
        {"Particles", "Particle Bloom", "Particle Bloom", "Particle Bloom", "Particle Bloom *"},
        {"Particles", "Light Dust", "LightDust", "LightDust", "Dust Style", "Dust Amount"},
        {"Particles", "Fog Dust", "Fog Dust", "Fog Dust", "Dust Type", "Dust Per Tick", "Dust Radius"},
        {"Particles", "Projectile Trails", "", "Arrow Line", "Arrow Trails", "Pearl Trails", "Projectile Width"},

        {"HUD", "Info Lines", "", "Health", "Game Version", "FPS", "Ping", "Memory", "Clock", "Game Time",
            "Coords", "Direction", "Nether Coords", "Biome", "Info Background", "Text Color"},
        {"HUD", "Panels", "", "Glass Bars", "Armor", "Durability Warning", "Effects Panel", "Top Plate", "Session Card",
            "Session Time", "Compass", "Keystrokes", "Counters", "Death Point", "Saturation", "Pickup Log",
            "Cooldowns", "Low Health"},
        {"HUD", "Layout", "", "HUD Layout", "Reset HUD", "HUD Scale"},
        {"HUD", "Block Scale", "", "Scale: *"},
        {"HUD", "Alerts", "", "Alert: *"},
        {"HUD", "Smooth Chat and Tab", "", "Smooth Chat", "Smooth Tab"},
        {"HUD", "Damage Numbers", "Damage Numbers", "Damage Numbers"},
        {"HUD", "Watermark", "Watermark", "Watermark", "Compact Watermark"},
        {"HUD", "Crosshair", "Crosshair", "Crosshair", "Crosshair *", "Attack Indicator", "Red On Target"},
        {"HUD", "Hotbar", "", "Hotbar *"},
        {"HUD", "Inventory Panel", "Inventory Panel", "Inventory *"},
        {"HUD", "Scoreboard and Chat", "", "Scoreboard*", "Bossbar*", "Chat *", "Nametag Health"},

        {"Music", "Player", "", "Music Player", "Music Volume", "Shuffle", "Repeat"},
        {"Music", "Mini Player", "Mini HUD", "Mini HUD", "Mini HUD Scale", "Mini *"},

        {"Settings", "Interface", "", "Language", "Menu Style", "Theme", "Effect Palette", "LiquidGlass", "Smooth Font", "Menu Blur", "Custom Main Menu", "Notifications"},
        {"Settings", "UI Sounds", "UI Sounds", "UI Sound*"},
        {"Settings", "Performance", "", "Boost Stats", "Ultra FPS", "Spawn Player Boost", "Nearby Player Limit", "Spawn Boost Key", "Fast World Render", "Entity Boost", "Entity Shadows Off", "Entity Distance", "Entity Limit", "Block Entity Boost", "Sign and Chest Distance", "No Enchant Glint", "No Weather and Portal FX", "Simple Fire and Water", "Fast Light", "Fast Particles", "Memory Cleaner", "FPS Boost", "Smart FPS", "Target FPS", "Lite Effects"},
        {"Settings", "Controls", "", "AutoSprint", "Smooth Zoom", "Zoom Power"},
        {"Settings", "Resource Packs", "", "*Pack"},
        {"Settings", "Profiles", "", "Presets", "Profile *", "Export Settings", "Import Settings"},
    };

    private static boolean matches(String name, String pattern) {
        if (pattern.startsWith("*")) {
            return name.endsWith(pattern.substring(1));
        }
        if (pattern.endsWith("*")) {
            return name.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return name.equals(pattern);
    }

    /** Каждая настройка попадает ровно в один пункт; забытые — в "Other". */
    static List<Group> build(List<MenuScreen.Module> all) {
        List<Group> groups = new ArrayList<>();
        List<MenuScreen.Module> rest = new ArrayList<>(all);
        for (String[] row : LAYOUT) {
            List<MenuScreen.Module> picked = new ArrayList<>();
            for (int i = 3; i < row.length; i++) {
                for (var it = rest.iterator(); it.hasNext();) {
                    var module = it.next();
                    if (module.tab().equals(row[0]) && matches(module.name(), row[i])) {
                        picked.add(module);
                        it.remove();
                    }
                }
            }
            if (!picked.isEmpty()) {
                groups.add(new Group(row[0], row[1], row[2].isEmpty() ? null : row[2], picked));
            }
        }
        for (String tab : MenuScreen.TABS) {
            var other = rest.stream().filter(m -> m.tab().equals(tab)).toList();
            if (!other.isEmpty()) {
                groups.add(new Group(tab, "Other", null, other));
            }
        }
        return groups;
    }

    /** Главный выключатель пункта, только если это действительно ON/OFF. */
    static MenuScreen.Module toggle(Group group) {
        for (var module : group.modules()) {
            if (module.name().equals(group.toggle()) && module.slider() == null) {
                String value = module.value().get();
                return value.equals("ON") || value.equals("OFF") ? module : null;
            }
        }
        return null;
    }

    private static final java.util.Map<Group, String> KEYS = new java.util.IdentityHashMap<>();
    private static final java.util.Map<Group, String> ON_KEYS = new java.util.IdentityHashMap<>();
    private static final java.util.Map<Group, String> COUNT_RU = new java.util.IdentityHashMap<>();
    private static final java.util.Map<Group, String> COUNT_EN = new java.util.IdentityHashMap<>();

    private static String countText(Group group) {
        int n = group.modules().size();
        return Lang.russian ? COUNT_RU.computeIfAbsent(group, g -> "Настроек: " + n)
            : COUNT_EN.computeIfAbsent(group, g -> n + (n == 1 ? " setting" : " settings"));
    }

    static void draw(MenuScreen m, DrawContext c, int mouseX, int mouseY) {
        var list = m.tabGroups();
        m.scroll = Math.max(0, Math.min(m.scroll, m.maxScroll()));
        long now = System.currentTimeMillis();
        int width = m.cardWidth();
        c.enableScissor(m.listX(), m.listY() - 2, m.left() + m.windowWidth(), m.listY() + m.listHeight());
        for (int i = 0; i < list.size(); i++) {
            Group group = list.get(i);
            int x = m.cardX(i);
            int y = m.listY() + (i / m.columns()) * ROW - Math.round(m.scrollShown);
            if (y + HEIGHT < m.listY() - 4 || y > m.listY() + m.listHeight() + 4) {
                continue; // ушла за область прокрутки
            }
            boolean hover = MenuScreen.inside(mouseX, mouseY, x, y, width, HEIGHT)
                && MenuScreen.inside(mouseX, mouseY, m.listX(), m.listY(), m.windowWidth(), m.listHeight());
            String key = KEYS.computeIfAbsent(group, g -> "group/" + g.tab() + g.title());
            float glow = m.hovers.getOrDefault(key, 0f);
            glow += ((hover ? 1f : 0f) - glow) * m.frameK;
            m.hovers.put(key, glow);
            float in = Math.max(0f, Math.min(1f, (now - m.tabAt - Math.min(i, 12) * 30L) / 240f));
            c.getMatrices().pushMatrix();
            c.getMatrices().translate((1 - in) * (1 - in) * 48, -glow * 1.5f);
            float bounce = m.cardScale(key, hover);
            c.getMatrices().translate(x + width / 2f, y + HEIGHT / 2f);
            c.getMatrices().scale(bounce, bounce);
            c.getMatrices().translate(-(x + width / 2f), -(y + HEIGHT / 2f));
            MenuScreen.Module main = toggle(group);
            float active = m.hovers.getOrDefault(ON_KEYS.computeIfAbsent(group, g -> "on/g/" + g.tab() + g.title()), 0f);
            active = me.armorhud.render.AnimationEngine.smooth(active,
                main != null && main.value().get().equals("ON") ? 1f : 0f, 10f,
                me.armorhud.render.AnimationEngine.delta());
            m.hovers.put(ON_KEYS.get(group), active);
            MenuStyle.card(c, x, y, width, HEIGHT, glow, active);
            Icons.draw(c, group.tab(), group.title(), x + 7, y + 9, 1f);
            int room = width - 30 - (main == null ? 16 : 46);
            MenuPaint.label(c, group.title(), room, 0.95f).draw(c, x + 29, y + 8, 0xFFFFFFFF);
            MenuPaint.small(c, countText(group), x + 29, y + 21, 0.65f, Theme.soft());
            if (main != null) {
                float goal = main.value().get().equals("ON") ? 1f : 0f;
                float knob = m.knobs.getOrDefault(key, goal);
                knob += (goal - knob) * m.frameK;
                m.knobs.put(key, knob);
                MenuPaint.switchKnob(c, x + width - 44, y + 12, knob);
            }
            Txt.draw(c, Fonts.of(c), main == null ? ">" : "\u2699", x + width - 13, y + 13, hover ? 0xFFFFFFFF : 0x90FFFFFF);
            c.getMatrices().popMatrix();
        }
        c.disableScissor();
        MenuPaint.scrollbar(c, m);
    }

    /** Щелчок по сетке пунктов: выключатель переключает, остальная карточка открывает окно. */
    static boolean click(MenuScreen m, double mx, double my, int button) {
        var list = m.tabGroups();
        int width = m.cardWidth();
        for (int i = 0; i < list.size(); i++) {
            int x = m.cardX(i);
            int y = m.listY() + (i / m.columns()) * ROW - Math.round(m.scrollShown);
            if (!MenuScreen.inside(mx, my, x, y, width, HEIGHT)) {
                continue;
            }
            MenuScreen.Module main = toggle(list.get(i));
            UiSounds.click();
            m.press("group/" + list.get(i).tab() + list.get(i).title());
            // ЛКМ по карточке переключает; ПКМ или шестерёнка открывают настройки.
            if (main != null && button == 0 && mx < x + width - 18) {
                main.click().accept(1);
                Notifications.show(list.get(i).title(), main.value().get().equals("ON"));
                Config.save();
            } else {
                m.openGroup(list.get(i));
            }
            return true;
        }
        return false;
    }
}
