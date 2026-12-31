package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import org.joml.Matrix4f;

/** Растяг экрана, компас, предупреждение о здоровье и плавные значения. */
public class Polish {
    public static int stretchX = 100; // проценты, 100 = без растяга
    public static int stretchY = 100;
    public static boolean compass = false;

    // Готовые пресеты для монитора 16:9 (ширина, %).
    private static final String[] PRESET_NAMES = {"Выкл", "16:10", "3:2", "4:3", "5:4"};
    private static final int[] PRESETS = {100, 111, 119, 133, 142};

    public static String presetName() {
        for (int i = 0; i < PRESETS.length; i++) {
            if (stretchX == PRESETS[i] && stretchY == 100) {
                return PRESET_NAMES[i];
            }
        }
        return "Свой";
    }

    /** Переключает на следующий или предыдущий пресет. */
    public static void preset(int direction) {
        int current = 0;
        for (int i = 0; i < PRESETS.length; i++) {
            if (stretchX >= PRESETS[i]) {
                current = i;
            }
        }
        stretchX = PRESETS[Math.floorMod(current + direction, PRESETS.length)];
        stretchY = 100;
    }
    public static boolean lowHealth = false;

    public static final String[] LITE_NAMES = {"ВЫКЛ", "ВКЛ", "АВТО"};
    public static int liteMode = 2;
    private static boolean slow;

    private static float shownX = 1f;
    private static float shownY = 1f;
    private static long stretchAt = System.nanoTime();

    /** Раз в тик. Два порога, чтобы режим не мигал туда-сюда. */
    public static void tick(int fps) {
        if (fps < 35) {
            slow = true;
        } else if (fps > 50) {
            slow = false;
        }
    }

    /** Лёгкий режим: без теней интерфейса и с меньшим числом эффектов. */
    public static boolean lite() {
        return Ultra.enabled || liteMode == 1 || liteMode == 2 && slow || Boost.level() >= 2;
    }

    /** Доля пути к цели за прошедшее время: одинаково плавно при любом FPS. */
    public static float ease(float seconds, float speed) {
        return 1f - (float) Math.exp(-Math.max(0f, Math.min(0.1f, seconds)) * speed);
    }

    static float stretchX() {
        return shownX;
    }

    static float stretchY() {
        return shownY;
    }

    /**
     * Растягивает проекцию мира. Картинка рисуется в родном разрешении, HUD не меняется.
     * Меньше 100% не бывает, поэтому видно не больше обычного.
     */
    public static void stretch(Matrix4f projection) {
        long now = System.nanoTime();
        float k = ease((now - stretchAt) / 1_000_000_000f, 10f);
        stretchAt = now;
        shownX += (stretchX / 100f - shownX) * k;
        shownY += (stretchY / 100f - shownY) * k;
        projection.scaleLocal(shownX, shownY, 1f);
    }

    public static void draw(DrawContext context, MinecraftClient client) {
        if (lowHealth) {
            drawLowHealth(context, client);
        }
    }

    /** Красные края экрана пульсируют, когда здоровья 30% или меньше. */
    private static void drawLowHealth(DrawContext context, MinecraftClient client) {
        float part = client.player.getHealth() / client.player.getMaxHealth();
        if (part > 0.3f || client.player.isDead()) {
            return;
        }
        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 180.0);
        float strength = (1f - part / 0.3f * 0.5f) * pulse;
        int width = context.getScaledWindowWidth();
        int height = context.getScaledWindowHeight();
        for (int i = 0; i < 24; i++) {
            float fade = 1f - i / 24f;
            int color = (int) (130 * strength * fade * fade) << 24 | 0xFF2038;
            context.fill(i, i, width - i, i + 1, color);
            context.fill(i, height - i - 1, width - i, height - i, color);
            context.fill(i, i + 1, i + 1, height - i - 1, color);
            context.fill(width - i - 1, i + 1, width - i, height - i - 1, color);
        }
    }

    /** Где на ленте стоит сторона света: разница углов в пределах -180..180. */
    public static float offset(float bearing, float yaw) {
        float d = (bearing - yaw) % 360f;
        if (d >= 180f) {
            d -= 360f;
        }
        if (d < -180f) {
            d += 360f;
        }
        return d;
    }

    /** Компас встаёт под плашку или водяной знак, если они заняли верх по центру. */
    static int compassTop(MinecraftClient client) {
        if (Plate.enabled) {
            return Plate.top(client, Plate.width(client)) + 20;
        }
        int left = client.getWindow().getScaledWidth() / 2 - 84;
        return Watermark.enabled && left < Watermark.width(client) + 8 ? 22 : 4;
    }

    static void drawCompass(DrawContext context, MinecraftClient client) {
        float yaw = client.gameRenderer.getCamera().getYaw();
        int half = 80;
        int center = context.getScaledWindowWidth() / 2;
        int y = compassTop(client);
        Ui.panel(context, center - half - 4, y, half * 2 + 8, 18, 8, Theme.rgb(), 0.2f);

        // В игре 0° — юг, 90° — запад, 180° — север, 270° — восток.
        String[] names = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        for (int bearing = 0; bearing < 360; bearing += 15) {
            float d = offset(bearing, yaw);
            if (Math.abs(d) > 90f) {
                continue;
            }
            int x = center + Math.round(d / 90f * half);
            int alpha = (int) (255 - Math.abs(d) / 90f * 200);
            if (bearing % 45 == 0) {
                String name = names[bearing / 45];
                int rgb = bearing == 180 ? 0xFF5566 : 0xFFFFFF;
                Txt.draw(context, Fonts.of(context), name,
                    x - Txt.width(Fonts.get(), name) / 2, y + 5, alpha << 24 | rgb);
            } else {
                context.fill(x, y + 7, x + 1, y + 11, alpha << 24 | 0xAAAAAA);
            }
        }
        drawPoints(context, client, yaw, center, half, y);
        context.fill(center, y + 1, center + 1, y + 4, Theme.accent());
        context.fill(center, y + 14, center + 1, y + 17, Theme.accent());
    }

    private static final int[] MARK_COLORS = {
        0x3DE0FF, 0xFFC933, 0xB34DFF, 0x55FF88, 0xFF4DA6, 0xFF8844, 0x88AAFF, 0xFFFFFF
    };

    /** Метки и точка смерти на компасе. Подпись получает та, на которую смотрят. */
    private static void drawPoints(DrawContext context, MinecraftClient client, float yaw, int center, int half, int y) {
        String label = null;
        int labelColor = 0;
        float best = 10f; // подпись появляется в пределах 10 градусов от центра
        var marks = Tracker.marks();
        BlockPos death = Features.death ? Tracker.death(client) : null;

        for (int i = 0; i <= marks.size(); i++) {
            BlockPos pos;
            String name;
            int rgb;
            if (i == marks.size()) {
                pos = death;
                name = "Смерть";
                rgb = 0xFF3040;
            } else {
                var mark = marks.get(i);
                pos = mark.world.equals(Tracker.dimensionOf(client)) ? mark.pos : null;
                name = mark.name;
                rgb = MARK_COLORS[i % MARK_COLORS.length];
            }
            if (pos == null) {
                continue;
            }
            double dx = pos.getX() + 0.5 - client.player.getX();
            double dz = pos.getZ() + 0.5 - client.player.getZ();
            float d = offset((float) Math.toDegrees(Math.atan2(-dx, dz)), yaw);
            // Точки за спиной прижимаются к краю ленты.
            int x = center + Math.round(Math.max(-90f, Math.min(90f, d)) / 90f * half);
            context.fill(x - 2, y + 14, x + 3, y + 19, 0xFF000000 | rgb);
            if (Math.abs(d) < best) {
                best = Math.abs(d);
                label = name + " " + (int) Math.hypot(dx, dz) + " м";
                labelColor = rgb;
            }
        }
        if (label != null) {
            Txt.draw(context, Fonts.of(context), label,
                center - Txt.width(Fonts.get(), label) / 2, y + 22, 0xFF000000 | labelColor);
        }
    }
}
