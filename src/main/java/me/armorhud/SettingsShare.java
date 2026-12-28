package me.armorhud;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.util.Properties;
import net.minecraft.client.MinecraftClient;

/** Перенос настроек через буфер обмена. */
public class SettingsShare {
    private static String result = "ЛКМ";

    public static String status() {
        return result;
    }

    public static void copy(MinecraftClient client) {
        try {
            Config.save();
            client.keyboard.setClipboard(Files.readString(Config.file()));
            result = "СКОПИРОВАНО";
        } catch (IOException e) {
            e.printStackTrace();
            result = "ОШИБКА";
        }
    }

    /** Прежние настройки остаются в armorhud.properties.bak. */
    public static void paste(MinecraftClient client) {
        String text = client.keyboard.getClipboard();
        try {
            Properties check = new Properties();
            check.load(new StringReader(text));
            if (!check.containsKey("version") || !check.containsKey("health") || !check.containsKey("armor")) {
                result = "НЕ НАСТРОЙКИ";
                return;
            }
            Config.save();
            Files.copy(Config.file(), Config.file().resolveSibling("armorhud.properties.bak"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(Config.file(), text);
            Config.load();
            result = "ЗАГРУЖЕНО";
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            result = "ОШИБКА";
        }
    }
}
