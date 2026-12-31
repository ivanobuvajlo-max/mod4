package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Сохранение настроек в config/armorhud.properties. Ядро: базовые флаги и ввод-вывод. */
public class Config {
    public static boolean version = false;
    public static boolean health = false;
    public static boolean armor = false;
    public static boolean fps = true;
    public static boolean coords = false;
    public static boolean particles = true;
    public static int particleColor = 5;
    public static boolean warnings = true, nether = false, direction = false, biome = false;
    public static boolean gameTime = false, clock = false, ping = false, memory = false;

    static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud.properties");
    }

    private static boolean loadedOnce;

    public static void load() {
        // Разовые миграции нужны только при запуске: профили и импорт берутся как сохранены.
        boolean startup = !loadedOnce;
        loadedOnce = true;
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
        particleColor = whole(p, "particleColor", particleColor, 0, 5);
        warnings = flag(p, "warnings", warnings);
        nether = flag(p, "nether", nether);
        direction = flag(p, "direction", direction);
        biome = flag(p, "biome", biome);
        gameTime = flag(p, "gameTime", gameTime);
        clock = flag(p, "clock", clock);
        ping = flag(p, "ping", ping);
        memory = flag(p, "memory", memory);
        ConfigVisuals.load(p);
        ConfigFeatures.load(p);
        ConfigExtras.load(p, startup);
    }

    public static void save() {
        Properties p = new Properties();
        put(p, "version", version);
        put(p, "health", health);
        put(p, "armor", armor);
        put(p, "fps", fps);
        put(p, "coords", coords);
        put(p, "particles", particles);
        put(p, "particleColor", particleColor);
        put(p, "warnings", warnings);
        put(p, "nether", nether);
        put(p, "direction", direction);
        put(p, "biome", biome);
        put(p, "gameTime", gameTime);
        put(p, "clock", clock);
        put(p, "ping", ping);
        put(p, "memory", memory);
        ConfigVisuals.save(p);
        ConfigFeatures.save(p);
        ConfigExtras.save(p);
        try (Writer writer = Files.newBufferedWriter(file())) {
            p.store(writer, "Armor HUD");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    static boolean flag(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, String.valueOf(fallback)));
    }

    /** Целое число в пределах min..max. Испорченное значение не ломает остальные. */
    static int whole(Properties p, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(p.getProperty(key, String.valueOf(fallback)));
            return Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static float decimal(Properties p, String key, float fallback, float min, float max) {
        try {
            float value = Float.parseFloat(p.getProperty(key, String.valueOf(fallback)));
            return Float.isNaN(value) ? fallback : Math.max(min, Math.min(max, value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static void put(Properties p, String key, Object value) {
        p.setProperty(key, String.valueOf(value));
    }
}
