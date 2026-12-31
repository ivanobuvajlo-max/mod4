package me.armorhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Избранное и плейлисты: lumen_music/user_playlists.json (UTF-8). */
public class Playlists {
    private static final class Data {
        Set<String> favorites = new LinkedHashSet<>();
        Map<String, List<String>> playlists = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Data data = new Data();
    private static boolean loaded;
    private static boolean broken;

    private static Path file() {
        return Music.folder().resolve("user_playlists.json");
    }

    private static String key(Path track) {
        return Music.folder().relativize(track).toString().replace('\\', '/');
    }

    static void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        if (!Files.exists(file())) {
            return;
        }
        try {
            Data read = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Data.class);
            if (read != null) {
                if (read.favorites != null) {
                    data.favorites = read.favorites;
                }
                if (read.playlists != null) {
                    data.playlists = read.playlists;
                }
            }
        } catch (IOException | RuntimeException e) {
            broken = true; // испорченный файл не перезаписываем
            Music.error = "user_playlists.json is damaged";
        }
    }

    private static void save() {
        if (broken) {
            return;
        }
        try {
            Files.createDirectories(Music.folder());
            Files.writeString(file(), GSON.toJson(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Music.error = "Cannot save playlists";
        }
    }

    static boolean favorite(Path track) {
        return data.favorites.contains(key(track));
    }

    static void toggleFavorite(Path track) {
        if (!data.favorites.remove(key(track))) {
            data.favorites.add(key(track));
        }
        save();
    }

    static List<String> names() {
        return new ArrayList<>(data.playlists.keySet());
    }

    static boolean create(String name) {
        String clean = name.strip();
        if (clean.isEmpty() || data.playlists.containsKey(clean)) {
            return false;
        }
        data.playlists.put(clean, new ArrayList<>());
        save();
        return true;
    }

    static void delete(String name) {
        data.playlists.remove(name);
        save();
    }

    static boolean contains(String name, Path track) {
        List<String> list = data.playlists.get(name);
        return list != null && list.contains(key(track));
    }

    static void toggle(String name, Path track) {
        List<String> list = data.playlists.get(name);
        if (list == null) {
            return;
        }
        if (!list.remove(key(track))) {
            list.add(key(track));
        }
        save();
    }

    static int size(String name) {
        List<String> list = data.playlists.get(name);
        return list == null ? 0 : list.size();
    }
}
