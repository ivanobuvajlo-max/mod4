package me.armorhud;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

/** Три профиля настроек: копии основного файла. */
public class Profiles {
    private static Path slot(int number) {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud-profile" + number + ".properties");
    }

    /** ЛКМ (direction = 1) загружает профиль, ПКМ (-1) сохраняет. */
    public static void click(int number, int direction) {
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

    public static String status(int number) {
        return Files.exists(slot(number)) ? "ЕСТЬ" : "ПУСТО";
    }
}
