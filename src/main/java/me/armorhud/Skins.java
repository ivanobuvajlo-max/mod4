package me.armorhud;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/** Свои скины и растянутая фигура. Всё видно только тебе. */
public class Skins {
    public static final String[] NAMES = {"Свой", "Тень", "Неоновый робот", "Лавовый голем", "Из файла"};
    private static final String[] KEYS = {"shadow", "robot", "lava"};
    public static final String[] SHAPES = {"Обычная", "Растянутая", "Длинная", "Малыш", "Плоская"};
    // ширина, высота, толщина
    private static final float[][] SCALES = {{1, 1, 1}, {1.7f, 0.85f, 1.7f}, {0.75f, 1.35f, 0.75f},
        {0.6f, 0.6f, 0.6f}, {1.35f, 1f, 0.25f}};
    public static int skin = 0;
    public static int shape = 0;

    private static boolean loaded;
    private static boolean fileReady;
    private static final AssetInfo.TextureAssetInfo[] builtIn = new AssetInfo.TextureAssetInfo[KEYS.length];
    private static AssetInfo.TextureAssetInfo custom;

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("armorhud-skin.png");
    }

    public static float scale(int axis) {
        return SCALES[shape][axis];
    }

    /** Перечитать картинку при следующем обращении. */
    public static void reload() {
        loaded = false;
    }

    /** null, если скин не меняется или файла нет. */
    public static AssetInfo.TextureAssetInfo texture() {
        if (skin == 0) {
            return null;
        }
        if (skin <= KEYS.length) {
            if (builtIn[skin - 1] == null) {
                builtIn[skin - 1] = new AssetInfo.TextureAssetInfo(Identifier.of("armorhud", "skin/" + KEYS[skin - 1]));
            }
            return builtIn[skin - 1];
        }
        if (!loaded) {
            loaded = true;
            fileReady = load();
        }
        if (fileReady && custom == null) {
            custom = new AssetInfo.TextureAssetInfo(Identifier.of("armorhud", "skin/custom"));
        }
        return fileReady ? custom : null;
    }

    private static boolean load() {
        if (!Files.isRegularFile(file())) {
            return false;
        }
        try (InputStream in = Files.newInputStream(file())) {
            NativeImage image = NativeImage.read(in);
            if (image.getWidth() != 64 || image.getHeight() != 64) {
                image.close();
                return false; // нужен обычный скин 64x64
            }
            MinecraftClient.getInstance().getTextureManager().registerTexture(
                Identifier.of("armorhud", "textures/skin/custom.png"),
                new NativeImageBackedTexture(() -> "armorhud skin", image));
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
}
