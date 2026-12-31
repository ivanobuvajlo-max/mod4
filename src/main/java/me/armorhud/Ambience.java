package me.armorhud;

import me.armorhud.core.ThemeEngine;
import me.armorhud.render.AnimationEngine;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.DefaultFramebufferSet;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Атмосфера мира (тонировка кадра без HUD) и лёгкий наклон камеры при стрейфе. */
public final class Ambience {
    private Ambience() {
    }

    public static final String[] NAMES = {"Выкл", "Авто", "Лаванда", "Холод", "Закат", "Мята", "Роза", "Ночь"};
    public static int mode = 0;
    public static int level = 2;   // 1..4
    public static int tilt = 1;    // градусы, 0 — выкл

    /** Плавное нарастание размытия под инвентарём, сундуками и паузой. */
    public static boolean screenBlur = true;
    /** Плавный выезд камеры при переключении на вид от третьего лица. */
    public static boolean smoothView = true;
    private static float blurShown;
    private static long blurFrame;

    public static int blur(int full) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean fading = screenBlur && !Ultra.enabled && client.world != null
            && (client.currentScreen instanceof HandledScreen<?> || client.currentScreen instanceof GameMenuScreen);
        if (client.currentScreen == null) {
            blurShown = 0f;
            return full;
        }
        if (!fading) {
            blurShown = 1f;
            return full;
        }
        if (blurFrame != AnimationEngine.frameId()) {
            blurFrame = AnimationEngine.frameId();
            // Скорость 22 даёт около 95% за 135 мс.
            blurShown = AnimationEngine.smooth(blurShown, 1f, 22f, AnimationEngine.delta());
        }
        return Math.round(full * blurShown);
    }

    private static final int[] COLORS = {0xBDB3FF, 0xA8CCFF, 0xFFBD8A, 0xB3FFDB, 0xFFB3DB, 0x8FA3FF};
    private static final Identifier[][] IDS = new Identifier[6][4];
    private static float roll;
    private static long rollFrame;

    private static int themedColor = -1, themedPreset;

    /** Пресет, ближайший по оттенку к цвету темы. */
    private static int themed() {
        // Своё небо важнее темы: мир окрашивается под его горизонт.
        int c = SunsetSky.active() ? SunsetSky.horizon() : ThemeEngine.primaryColor();
        if (c == themedColor) {
            return themedPreset; // небо и тема не менялись
        }
        themedColor = c;
        float hue = java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null)[0];
        int best = 0;
        float near = 2f;
        for (int i = 0; i < 5; i++) {
            int p = COLORS[i];
            float d = Math.abs(hue - java.awt.Color.RGBtoHSB(p >> 16 & 255, p >> 8 & 255, p & 255, null)[0]);
            d = Math.min(d, 1f - d);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        themedPreset = best;
        return best;
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (mode == 0 || Ultra.enabled || client.world == null) {
            return;
        }
        int preset = mode == 1 ? themed() : mode - 2;
        if (IDS[preset][level - 1] == null) {
            IDS[preset][level - 1] = Identifier.of("armorhud", "grade_" + preset + "_" + level);
        }
        PostEffectProcessor effect = client.getShaderLoader().loadPostEffect(IDS[preset][level - 1],
            DefaultFramebufferSet.MAIN_ONLY);
        if (effect != null) {
            effect.render(client.getFramebuffer(), PostPool.POOL);
        }
    }

    /** Плавный крен в сторону движения боком; считается один раз за кадр. */
    public static void tilt(MatrixStack matrices) {
        if (tilt == 0 && roll == 0f) {
            return;
        }
        var player = MinecraftClient.getInstance().player;
        if (player == null) {
            roll = 0f;
            return;
        }
        if (rollFrame != AnimationEngine.frameId()) {
            rollFrame = AnimationEngine.frameId();
            double yaw = Math.toRadians(player.getYaw());
            // Смещение за тик вдоль оси «вправо».
            double side = -(player.getX() - player.lastRenderX) * Math.cos(yaw)
                - (player.getZ() - player.lastRenderZ) * Math.sin(yaw);
            float target = (float) Math.max(-1, Math.min(1, side / 0.22)) * tilt;
            roll = AnimationEngine.smooth(roll, target, 8f, AnimationEngine.delta());
        }
        if (Math.abs(roll) > 0.01f) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(roll));
        }
    }

    static void load(java.util.Properties p) {
        mode = Config.whole(p, "ambience.mode", mode, 0, NAMES.length - 1);
        level = Config.whole(p, "ambience.level", level, 1, 4);
        tilt = Config.whole(p, "camera.tilt", tilt, 0, 3);
        screenBlur = Config.flag(p, "screen.blurFade", screenBlur);
        smoothView = Config.flag(p, "camera.smoothF5", smoothView);
        MotionBlur.percent = Config.whole(p, "motionPercent", MotionBlur.percent, 10, 40);
    }

    static void save(java.util.Properties p) {
        Config.put(p, "ambience.mode", mode);
        Config.put(p, "ambience.level", level);
        Config.put(p, "camera.tilt", tilt);
        Config.put(p, "screen.blurFade", screenBlur);
        Config.put(p, "camera.smoothF5", smoothView);
        Config.put(p, "motionPercent", MotionBlur.percent);
    }
}
