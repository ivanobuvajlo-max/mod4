package me.armorhud;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.resource.ResourcePackProfile;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Встроенные паки по категориям: в каждой категории включён максимум один. Выбор хранит сама игра. */
public class Packs {
    public static final String[] CATS = {"Мечи", "Броня", "Предметы", "Блоки", "Худ", "Частицы", "Инвентари", "Тотем", "Звуки"};
    public static final String[] KEYS = {"swords", "armor", "items", "blocks", "hud", "particles", "menu", "totem", "sounds"};
    private static final String[][] SOURCES = {
        {"agz", "dasha", "king", "neth", "portih"},
        {"agz", "neth", "portih", "lats", "lamel", "mail", "scale", "legion", "cuirass"},
        {"agz", "dasha", "king", "neth", "portih"},
        {"agz", "dasha", "king", "portih"},
        {"agz", "dasha", "king", "portih"},
        {"agz", "dasha", "king", "portih"},
        {"agz", "dasha", "king", "portih"},
        {"agz", "dasha", "king", "portih"},
        {"agz"}
    };
    private static final java.util.Map<String, String> NAMES = java.util.Map.ofEntries(
        java.util.Map.entry("agz", "AGZ"),
        java.util.Map.entry("dasha", "DASHA"),
        java.util.Map.entry("king", "KingKB"),
        java.util.Map.entry("neth", "Netherite"),
        java.util.Map.entry("portih", "Portih"),
        java.util.Map.entry("lats", "Латы"),
        java.util.Map.entry("lamel", "Ламелляр"),
        java.util.Map.entry("mail", "Кольчуга"),
        java.util.Map.entry("scale", "Чешуя"),
        java.util.Map.entry("legion", "Легионер"),
        java.util.Map.entry("cuirass", "Кираса"));

    private static final long[] shownAt = new long[CATS.length];
    private static final String[] shown = new String[CATS.length];

    public static void register() {
        ModContainer mod = FabricLoader.getInstance().getModContainer("armorhud").orElseThrow();
        for (int c = 0; c < KEYS.length; c++) {
            for (String source : SOURCES[c]) {
                ResourceManagerHelper.registerBuiltinResourcePack(Identifier.of("armorhud", source + "_" + KEYS[c]), mod,
                    Text.literal(CATS[c] + ": " + NAMES.get(source)), ResourcePackActivationType.NORMAL);
            }
        }
    }

    private static String profile(ResourcePackManager manager, int cat, int source) {
        String end = "armorhud:" + SOURCES[cat][source] + "_" + KEYS[cat];
        for (ResourcePackProfile p : manager.getProfiles()) {
            if (p.getId().endsWith(end)) {
                return p.getId();
            }
        }
        return null;
    }

    private static int current(int cat) {
        ResourcePackManager manager = MinecraftClient.getInstance().getResourcePackManager();
        for (int i = 0; i < SOURCES[cat].length; i++) {
            String id = profile(manager, cat, i);
            if (id != null && manager.getEnabledIds().contains(id)) {
                return i;
            }
        }
        return -1;
    }

    public static String[] options(int cat) {
        String[] out = new String[SOURCES[cat].length + 1];
        out[0] = "ВЫКЛ";
        for (int i = 0; i < SOURCES[cat].length; i++) {
            out[i + 1] = NAMES.get(SOURCES[cat][i]);
        }
        return out;
    }

    public static String name(int cat) {
        long time = System.currentTimeMillis();
        if (time - shownAt[cat] > 500) {
            shownAt[cat] = time;
            int now = current(cat);
            shown[cat] = now < 0 ? "ВЫКЛ" : NAMES.get(SOURCES[cat][now]);
        }
        return shown[cat];
    }

    /** Левая кнопка листает вперёд, правая назад. */
    public static void cycle(int cat, int step) {
        shownAt[cat] = 0;
        MinecraftClient client = MinecraftClient.getInstance();
        ResourcePackManager manager = client.getResourcePackManager();
        int count = SOURCES[cat].length + 1;
        int next = Math.floorMod(current(cat) + 1 + step, count) - 1;
        for (int i = 0; i < SOURCES[cat].length; i++) {
            String id = profile(manager, cat, i);
            if (id != null) {
                if (i == next) {
                    manager.enable(id);
                } else {
                    manager.disable(id);
                }
            }
        }
        client.options.refreshResourcePacks(manager);
    }
}
