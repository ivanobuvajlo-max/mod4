package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

/**
 * Объёмные светящиеся частицы. Они привязаны к миру: когда идёшь, ближние
 * пролетают быстрее дальних, отсюда ощущение глубины.
 */
public class LightDust {
    public static boolean enabled = true;
    public static final String[] NAMES = {"Звёздная пыль", "Светлячки", "Лепестки", "Снежное боке", "Сияние"};
    public static int style = 0;
    public static int amount = 90;

    public static void render(MinecraftClient client, float delta) {
        if (!enabled || Boost.level() == 3) {
            return;
        }
        Vec3d eye = client.player.getLerpedPos(delta).add(0, 1.6, 0);
        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        double t = System.currentTimeMillis() % 3_600_000 / 1000.0;
        int count = Polish.lite() ? amount / 3 : amount;

        for (int i = 0; i < count; i++) {
            double fall = style == 2 ? -0.45 : style == 3 ? -0.3 : 0.06;
            double sway = style == 1 ? 0.9 : 0.4;
            double x = wrap(Solid.noise(i, 1) * 24 + Math.sin(t * 0.5 + i) * sway - eye.x, 24);
            double y = wrap(Solid.noise(i, 2) * 14 + t * fall * (0.6 + Solid.noise(i, 4)) - eye.y, 14);
            double z = wrap(Solid.noise(i, 3) * 24 + Math.cos(t * 0.4 + i * 2) * sway - eye.z, 24);
            double distance = Math.sqrt(x * x + y * y + z * z);
            if (distance < 1.6) {
                continue; // не лезут в глаза
            }
            // у краёв коробки частицы растворяются, а не выскакивают
            double edge = Math.max(Math.abs(x) / 12, Math.max(Math.abs(y) / 7, Math.abs(z) / 12));
            double fade = Math.min(1, (1 - edge) * 4) * Math.min(1, (distance - 1.6) / 1.5);
            double twinkle = 0.6 + 0.4 * Math.sin(t * (1.5 + 2 * Solid.noise(i, 5)) + i);
            int alpha = (int) (230 * fade * twinkle);
            double size = 0.012 + 0.035 * Math.pow(Solid.noise(i, 6), 2);
            int rgb = switch (style) {
                case 1 -> 0xD8FF6A;
                case 2 -> i % 3 == 0 ? 0xFFD6EA : 0xFF8FC4;
                case 3 -> 0xE8F4FF;
                case 4 -> java.awt.Color.HSBtoRGB((float) ((0.5 + 0.35 * Solid.noise(i, 7) + t * 0.03) % 1.0), 0.35f, 1f) & 0xFFFFFF;
                default -> i % 3 == 0 ? 0xFFFFFF : HitParticles.color();
            };
            Vec3d p = eye.add(x, y, z);
            if (style == 2) { // лепесток поворачивается на лету
                double a = t * 2 + i;
                Vec3d w = right.multiply(Math.cos(a) * size * 2.4).add(up.multiply(Math.sin(a) * size * 2.4));
                Vec3d h = right.multiply(-Math.sin(a) * size).add(up.multiply(Math.cos(a) * size));
                Solid.quad(p.add(w), p.add(h), p.subtract(w), p.subtract(h), rgb, alpha / 255f);
                continue;
            }
            TargetMarker.dot(p, right, up, size * 4.5, (alpha / 9) << 24 | rgb);
            TargetMarker.dot(p, right, up, size * 2.2, (alpha / 4) << 24 | rgb);
            TargetMarker.dot(p, right, up, size * 0.8, alpha << 24 | Solid.mix(rgb, 0xFFFFFF, 0.6));
            if (i % 6 == 0) { // часть частиц искрится тонкими лучами
                double ray = size * 7 * twinkle;
                Lines.line(p.add(right.multiply(-ray)), p.add(right.multiply(ray)), rgb, alpha / 420f, 1f);
                Lines.line(p.add(up.multiply(-ray)), p.add(up.multiply(ray)), rgb, alpha / 420f, 1f);
            }
        }
    }

    private static double wrap(double value, double size) {
        double m = value % size;
        if (m < 0) {
            m += size;
        }
        return m - size / 2;
    }
}
