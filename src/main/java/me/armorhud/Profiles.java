package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

/** Три профиля настроек: копии основного файла. */
public class Profiles {
    private static final long[] checkedAt = new long[4];
    private static final boolean[] present = new boolean[4];

    private static Path slot(int number) {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud-profile" + number + ".properties");
    }

    /** ЛКМ (direction = 1) загружает профиль, ПКМ (-1) сохраняет. */
    public static void click(int number, int direction) {
        checkedAt[number] = 0; // статус перечитать
        try {
            if (direction < 0) {
                Config.save();
                Files.copy(Config.file(), slot(number), StandardCopyOption.REPLACE_EXISTING);
                Files.writeString(slot(number), "\nboostLevel=" + Boost.level() + "\n", StandardOpenOption.APPEND);
            } else if (Files.exists(slot(number))) {
                Files.copy(slot(number), Config.file(), StandardCopyOption.REPLACE_EXISTING);
                applyBoost(slot(number)); // до загрузки: «умный» режим возьмёт значения профиля
                Config.load();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** В старых профилях уровня нет — тогда буст не трогаем. */
    private static void applyBoost(Path file) throws IOException {
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            p.load(reader);
        }
        String saved = p.getProperty("boostLevel");
        if (saved != null && saved.matches("[0-3]")) {
            Boost.set(MinecraftClient.getInstance().options, Integer.parseInt(saved));
        }
    }

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("lumen_profiles");
    }

    /** Имя файла: буквы, цифры, пробел, _ и -. */
    static String clean(String name) {
        return name.replaceAll("[^\\p{L}\\p{N} _-]", "").strip();
    }

    static List<String> names() {
        List<String> names = new ArrayList<>();
        if (Files.isDirectory(folder())) {
            try (Stream<Path> files = Files.list(folder())) {
                files.map(f -> f.getFileName().toString()).filter(f -> f.endsWith(".properties"))
                    .forEach(f -> names.add(f.substring(0, f.length() - ".properties".length())));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        Collections.sort(names);
        return names;
    }

    static boolean save(String name) {
        try {
            Config.save();
            Files.createDirectories(folder());
            Path target = folder().resolve(name + ".properties");
            Files.copy(Config.file(), target, StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(target, "\nboostLevel=" + Boost.level() + "\n", StandardOpenOption.APPEND);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    static boolean load(String name) {
        Path source = folder().resolve(name + ".properties");
        try {
            if (!Files.exists(source)) {
                return false;
            }
            Files.copy(source, Config.file(), StandardCopyOption.REPLACE_EXISTING);
            applyBoost(source);
            Config.load();
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    static void delete(String name) {
        try {
            Files.deleteIfExists(folder().resolve(name + ".properties"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String status(int number) {
        long now = System.currentTimeMillis();
        if (now - checkedAt[number] > 1_000) {
            checkedAt[number] = now;
            present[number] = Files.exists(slot(number));
        }
        return present[number] ? "ЕСТЬ" : "ПУСТО";
    }
}
