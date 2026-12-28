package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Анимированная метка на цели под прицелом. Берётся только то, что игра сама
 * считает целью: в пределах досягаемости и не за стеной.
 */
public class TargetMarker {
    public static final String[] STYLES = {"Выкл", "Кольцо", "Орбиты", "Уголки", "Кубики", "Кристаллы", "Печать", "Спираль", "Свечение", "Стрелки", "Стрелки двойные", "Призраки"};
    public static final String[] COLOR_NAMES = {"Как тема", "Белый", "Радуга", "Красный", "Золото"};

    public static int style = 0;
    public static int color = 0;
    public static int speed = 100;
    public static int size = 100;
    public static boolean hitFlash = true;

    private static final long APPEAR = 220;
    private static final long FADE = 180;

    private static LivingEntity target;
    private static long appearedAt;
    private static long lastSeen;
    private static double time;
    private static long lastFrame = System.nanoTime();

    // Параметры текущего кадра.
    private static int rgb;
    private static float alpha;

    public static void render(MinecraftClient client, float delta) {
        long now = System.currentTimeMillis();
        long nano = System.nanoTime();
        time += Math.min(0.1, (nano - lastFrame) / 1_000_000_000.0) * speed / 100.0;
        lastFrame = nano;

        if (style == 0) {
            target = null;
            return;
        }
        if (client.targetedEntity instanceof LivingEntity living && !living.isInvisible()) {
            if (living != target || now - lastSeen > FADE) {
                appearedAt = now;
            }
            target = living;
            lastSeen = now;
        }
        if (target == null || now - lastSeen > FADE || target.isRemoved() || !target.isAlive()
                || target.isInvisible()) {
            target = null;
            return;
        }

        // Появление: метка сжимается к цели. Уход: быстро гаснет.
        double appear = Math.min(1.0, (now - appearedAt) / (double) APPEAR);
        double eased = 1 - Math.pow(1 - appear, 3);
        alpha = (float) (eased * (1 - (now - lastSeen) / (double) FADE));
        double scale = (1.6 - 0.6 * eased) * size / 100.0;

        rgb = pickColor();
        if (hitFlash && target.hurtTime > 0) {
            // Краснеет и плавно возвращает свой цвет.
            float k = Math.min(1f, Math.max(0f, (target.hurtTime - delta) / 8f));
            int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
            rgb = (int) (r + (255 - r) * k) << 16 | (int) (g + (48 - g) * k) << 8 | (int) (b + (64 - b) * k);
            scale *= 1 + target.hurtTime * 0.012;
        }

        Vec3d feet = target.getLerpedPos(delta);
        double height = target.getHeight();
        double radius = Math.max(0.45, target.getWidth() * 0.95) * scale;
        Vec3d middle = feet.add(0, height / 2, 0);

        switch (style) {
            case 1 -> scanRing(feet, height, radius);
            case 2 -> orbits(middle, radius * 1.15);
            case 3 -> corners(client, middle, radius, height / 2 * scale);
            case 4 -> cubes(middle, radius * 1.25, height);
            case 5 -> crystals(middle, radius * 1.2, height);
            case 6 -> seal(feet.add(0, 0.04, 0), radius * 1.3);
            case 7 -> spiral(feet, height, radius);
            case 8 -> glow(client, middle, target.getWidth() * 0.75 * scale, height / 2 * scale);
            case 9 -> arrows(client, middle, radius * 1.15, height / 2 * scale, 1);
            case 10 -> arrows(client, middle, radius * 1.15, height / 2 * scale, 2);
            case 11 -> ghosts(client, middle, radius * 1.1, height);
            default -> {
            }
        }
    }

    private static int pickColor() {
        return switch (color) {
            case 1 -> 0xFFFFFF;
            case 2 -> java.awt.Color.HSBtoRGB((float) (time * 0.25 % 1.0), 0.7f, 1f) & 0xFFFFFF;
            case 3 -> 0xFF3040;
            case 4 -> 0xFFC933;
            default -> Theme.rgb();
        };
    }

    private static void line(Vec3d a, Vec3d b, float opacity, float width) {
        Lines.line(a, b, rgb, alpha * opacity, width);
    }

    private static Vec3d around(Vec3d center, double radius, double angle, double up) {
        return center.add(Math.cos(angle) * radius, up, Math.sin(angle) * radius);
    }

    private static void circle(Vec3d center, double radius, float opacity, float width) {
        for (int i = 0; i < 40; i++) {
            line(around(center, radius, Math.PI * 2 * i / 40, 0),
                around(center, radius, Math.PI * 2 * (i + 1) / 40, 0), opacity, width);
        }
    }

    /** Кольцо ходит вверх-вниз и оставляет шлейф. */
    private static void scanRing(Vec3d feet, double height, double radius) {
        for (int i = 0; i < 6; i++) {
            double wave = (1 + Math.sin(time * 3 - i * 0.17)) / 2;
            circle(feet.add(0, wave * height, 0), radius, 1f - i * 0.17f, i == 0 ? 5f : 2.5f);
        }
    }

    /** Два наклонных кольца и по светящейся комете на каждом. */
    private static void orbits(Vec3d middle, double radius) {
        for (int ring = 0; ring < 2; ring++) {
            double tilt = ring == 0 ? 0.55 : -0.55;
            double head = time * (ring == 0 ? 3.2 : -3.2);
            for (int i = 0; i < 28; i++) {
                double a = head - i * 0.09 * (ring == 0 ? 1 : -1);
                double b = head - (i + 1) * 0.09 * (ring == 0 ? 1 : -1);
                line(around(middle, radius, a, Math.sin(a) * radius * tilt),
                    around(middle, radius, b, Math.sin(b) * radius * tilt), 1f - i / 28f, 6f - i * 0.15f);
            }
        }
    }

    /** Четыре уголка, повёрнутые к камере, слегка «дышат». */
    private static void corners(MinecraftClient client, Vec3d middle, double halfWidth, double halfHeight) {
        double yaw = Math.toRadians(client.gameRenderer.getCamera().getYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        double pulse = 1 + 0.07 * Math.sin(time * 5);
        double w = halfWidth * pulse;
        double h = halfHeight * pulse;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                Vec3d corner = middle.add(right.multiply(sx * w)).add(0, sy * h, 0);
                line(corner, corner.subtract(right.multiply(sx * w * 0.45)), 1f, 5f);
                line(corner, corner.add(0, -sy * h * 0.3, 0), 1f, 5f);
            }
        }
    }

    /** Вращающиеся каркасные кубики вокруг цели. */
    private static void cubes(Vec3d middle, double radius, double height) {
        for (int i = 0; i < 6; i++) {
            double orbit = time * 1.6 + Math.PI * 2 * i / 6;
            Vec3d center = around(middle, radius, orbit, Math.sin(time * 2.4 + i * 1.9) * height * 0.32);
            double turn = time * 3 + i;
            double s = 0.09;
            for (int k = 0; k < 4; k++) {
                double a = turn + Math.PI / 2 * k;
                double b = a + Math.PI / 2;
                Vec3d low = around(center, s, a, -s * 0.7);
                Vec3d high = around(center, s, a, s * 0.7);
                line(low, around(center, s, b, -s * 0.7), 1f, 3f);
                line(high, around(center, s, b, s * 0.7), 1f, 3f);
                line(low, high, 1f, 3f);
            }
        }
    }

    /** Парящие кристаллы-октаэдры. */
    private static void crystals(Vec3d middle, double radius, double height) {
        for (int i = 0; i < 5; i++) {
            double orbit = -time * 1.3 + Math.PI * 2 * i / 5;
            Vec3d c = around(middle, radius, orbit, Math.sin(time * 2 + i * 2.5) * height * 0.28);
            Vec3d top = c.add(0, 0.17, 0);
            Vec3d bottom = c.add(0, -0.17, 0);
            for (int k = 0; k < 4; k++) {
                Vec3d a = around(c, 0.07, time * 2.5 + Math.PI / 2 * k, 0);
                Vec3d b = around(c, 0.07, time * 2.5 + Math.PI / 2 * (k + 1), 0);
                line(a, b, 0.8f, 2.5f);
                line(top, a, 1f, 3f);
                line(bottom, a, 1f, 3f);
            }
        }
    }

    /** Магический круг под ногами цели: два кольца и две звезды. */
    private static void seal(Vec3d center, double radius) {
        circle(center, radius, 1f, 4f);
        circle(center, radius * 0.82, 0.6f, 2f);
        for (int i = 0; i < 3; i++) {
            double step = Math.PI * 2 / 3;
            double a = time * 1.2 + step * i;
            double b = -time * 1.2 + step * i + Math.PI / 3;
            line(around(center, radius * 0.82, a, 0), around(center, radius * 0.82, a + step, 0), 0.9f, 3f);
            line(around(center, radius * 0.82, b, 0), around(center, radius * 0.82, b + step, 0), 0.9f, 3f);
        }
    }

    /** Мягкий ореол вокруг цели: несколько слоёв, чем дальше, тем прозрачнее. */
    private static void glow(MinecraftClient client, Vec3d middle, double halfWidth, double halfHeight) {
        double yaw = Math.toRadians(client.gameRenderer.getCamera().getYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        double pulse = 1 + 0.03 * Math.sin(time * 4);
        for (int layer = 0; layer < 5; layer++) {
            double w = (halfWidth + layer * 0.035) * pulse;
            double h = (halfHeight + layer * 0.035) * pulse;
            float opacity = 0.9f - layer * 0.18f;
            Vec3d previous = null;
            for (int i = 0; i <= 48; i++) {
                double a = Math.PI * 2 * i / 48;
                // Степень меньше единицы даёт скруглённый прямоугольник, а не овал.
                double x = Math.signum(Math.cos(a)) * Math.pow(Math.abs(Math.cos(a)), 0.5) * w;
                double y = Math.signum(Math.sin(a)) * Math.pow(Math.abs(Math.sin(a)), 0.5) * h;
                Vec3d next = middle.add(right.multiply(x)).add(0, y, 0);
                if (previous != null) {
                    line(previous, next, opacity, 7f);
                }
                previous = next;
            }
        }
    }

    /** Четыре шеврона смотрят на цель и плавно сходятся и расходятся. */
    private static void arrows(MinecraftClient client, Vec3d middle, double halfWidth, double halfHeight, int rows) {
        double yaw = Math.toRadians(client.gameRenderer.getCamera().getYaw());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(0, 1, 0);
        double pulse = 0.08 * (1 + Math.sin(time * 4));
        for (int i = 0; i < 4; i++) {
            Vec3d out = i == 0 ? right : i == 1 ? up : i == 2 ? right.multiply(-1) : up.multiply(-1);
            Vec3d side = i % 2 == 0 ? up : right;
            double distance = (i % 2 == 0 ? halfWidth : halfHeight) + pulse;
            for (int row = 0; row < rows; row++) {
                Vec3d tip = middle.add(out.multiply(distance + row * 0.17));
                Vec3d back = tip.add(out.multiply(0.2));
                chevron(tip, back, side, 1f - row * 0.45f);
            }
        }
    }

    private static void chevron(Vec3d tip, Vec3d back, Vec3d side, float opacity) {
        int argb = (int) (230 * alpha * opacity) << 24 | rgb;
        Vec3d thickness = back.subtract(tip).multiply(0.55);
        for (int s = -1; s <= 1; s += 2) {
            Vec3d wing = back.add(side.multiply(s * 0.2));
            GizmoDrawing.quad(tip, wing, wing.add(thickness), tip.add(thickness), DrawStyle.filled(argb));
        }
    }

    /** Три огонька с длинными хвостами кружат вокруг цели. */
    private static void ghosts(MinecraftClient client, Vec3d middle, double radius, double height) {
        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        int tail = Polish.lite() ? 10 : 22;
        for (int ghost = 0; ghost < 3; ghost++) {
            for (int i = tail - 1; i >= 0; i--) {
                double part = i / (double) tail;
                double t = time * 2.8 - part * 1.5;
                double angle = t + Math.PI * 2 * ghost / 3;
                Vec3d c = around(middle, radius, angle, Math.sin(t * 0.9 + ghost * 2.1) * height * 0.38);
                double size = 0.085 * (1 - part * 0.75);
                double fade = 1 - part;
                dot(c, right, up, size * 2.1, (int) (45 * alpha * fade) << 24 | rgb);
                dot(c, right, up, size, (int) (210 * alpha * fade) << 24 | rgb);
                if (i == 0) {
                    dot(c, right, up, size * 0.45, (int) (255 * alpha) << 24 | 0xFFFFFF);
                }
            }
        }
    }

    static void dot(Vec3d c, Vec3d right, Vec3d up, double r, int argb) {
        if ((argb >>> 24) < 4) {
            return;
        }
        if (Glow.add(c, r, argb)) {
            return;
        }
        DrawStyle style = DrawStyle.filled(argb);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, b = a + Math.PI / 4, e = a + Math.PI / 2;
            GizmoDrawing.quad(c, spot(c, right, up, r, a), spot(c, right, up, r, b),
                spot(c, right, up, r, e), style);
        }
    }

    private static Vec3d spot(Vec3d c, Vec3d right, Vec3d up, double r, double angle) {
        return c.add(right.multiply(Math.cos(angle) * r)).add(up.multiply(Math.sin(angle) * r));
    }

    private static void spiral(Vec3d feet, double height, double radius) {
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 40; i++) {
                double p = i / 40.0;
                double n = (i + 1) / 40.0;
                double offset = time * 4 + strand * Math.PI;
                line(around(feet, radius, offset + p * Math.PI * 3, p * height),
                    around(feet, radius, offset + n * Math.PI * 3, n * height),
                    (float) Math.sin(Math.PI * p) , 4f);
            }
        }
    }
}
