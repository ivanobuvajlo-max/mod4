package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Глубокое небо: градиент, туманность, три слоя звёзд и падающие звёзды.
 * Слои на разном расстоянии, поэтому небо выглядит объёмным. Горы их заслоняют.
 */
public class DeepSky {
    public static boolean enabled = true;
    public static final String[] NAMES = {"Космос", "Сакура", "Изумруд", "Закат"};
    public static int palette = 0;
    public static int power = 70; // %

    // верх неба, туманность 1, туманность 2
    private static final int[][] COLORS = {
        {0x1B1452, 0x7A3CFF, 0x1FB6FF}, {0x4A1650, 0xFF5FB0, 0xB58CFF},
        {0x06303A, 0x1FE0A0, 0x2A7BFF}, {0x3A1250, 0xFF6A3D, 0xFF3D8A}
    };

    public static void render(MinecraftClient client, float delta) {
        if (!enabled || Boost.level() == 3 || client.world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        // Днём эффект почти прозрачный, после заката проявляется полностью.
        long day = client.world.getTimeOfDay() % 24_000;
        double night = Math.max(0, Math.min(1, Math.min(day - 11_500, 23_800 - day) / 1500.0));
        float strength = (float) ((0.22 + 0.78 * night) * power / 100.0);
        Vec3d center = client.player.getLerpedPos(delta).add(0, 1.6, 0);
        double t = System.currentTimeMillis() % 3_600_000 / 1000.0;
        int[] c = COLORS[palette];
        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));

        gradient(center, c[0], strength);
        boolean lite = Polish.lite();

        // Туманность: облака из мягких кругов, медленно плывут.
        for (int i = 0; i < (lite ? 8 : 18); i++) {
            double az = Solid.noise(i / 3, 4) * Math.PI * 2 + Solid.noise(i, 5) * 0.55 + t * 0.004;
            double el = 0.35 + Solid.noise(i / 3, 6) * 0.6 + Solid.noise(i, 7) * 0.2;
            Vec3d p = dome(center, az, el, 88);
            double size = 8 + 10 * Solid.noise(i, 8);
            int rgb = i % 2 == 0 ? c[1] : c[2];
            int alpha = (int) (11 * strength * (0.8 + 0.2 * Math.sin(t * 0.4 + i)));
            for (int layer = 3; layer >= 1; layer--) {
                TargetMarker.dot(p, right, up, size * layer / 3.0, alpha << 24 | rgb);
            }
        }

        // Звёзды: дальние мелкие и много, ближние крупные и мерцают.
        int[] count = lite ? new int[] {60, 25, 6} : new int[] {170, 60, 14};
        double[] radius = {95, 80, 66};
        double[] size = {0.13, 0.2, 0.3};
        for (int layer = 0; layer < 3; layer++) {
            for (int i = 0; i < count[layer]; i++) {
                int id = i + layer * 1000;
                double az = Solid.noise(id, 1) * Math.PI * 2 + t * 0.002 * (layer + 1);
                double el = Math.asin(0.12 + 0.88 * Solid.noise(id, 2));
                double twinkle = 0.55 + 0.45 * Math.sin(t * (1 + 3 * Solid.noise(id, 3)) + id);
                Vec3d p = dome(center, az, el, radius[layer]);
                int rgb = Solid.mix(0xFFFFFF, i % 2 == 0 ? c[1] : c[2], Solid.noise(id, 9) * 0.6);
                int alpha = (int) (255 * night * twinkle * power / 100.0);
                TargetMarker.dot(p, right, up, size[layer], alpha << 24 | rgb);
                if (layer == 2) {
                    TargetMarker.dot(p, right, up, size[layer] * 3.2, (alpha / 7) << 24 | rgb);
                    Lines.line(p.add(right.multiply(-1.1 * twinkle)), p.add(right.multiply(1.1 * twinkle)),
                        rgb, alpha / 500f, 1.5f);
                    Lines.line(p.add(up.multiply(-1.1 * twinkle)), p.add(up.multiply(1.1 * twinkle)),
                        rgb, alpha / 500f, 1.5f);
                }
            }
        }

        // Падающая звезда раз в несколько секунд.
        if (night > 0.3) {
            int shot = (int) (t / 4.5);
            double life = (t % 4.5) / 0.9;
            if (life < 1) {
                double az = Solid.noise(shot, 11) * Math.PI * 2;
                double el = 0.6 + Solid.noise(shot, 12) * 0.5;
                for (int i = 0; i < 12; i++) {
                    double p = life - i * 0.022, q = p - 0.022;
                    if (q > 0) {
                        Lines.line(dome(center, az + p * 0.55, el - p * 0.3, 74),
                            dome(center, az + q * 0.55, el - q * 0.3, 74),
                            Solid.mix(0xFFFFFF, c[2], i / 11.0),
                            (float) ((1 - i / 12.0) * Math.sin(Math.PI * life) * night), 4f);
                    }
                }
            }
        }
    }

    private static Vec3d dome(Vec3d center, double az, double el, double radius) {
        return center.add(Math.cos(az) * Math.cos(el) * radius, Math.sin(el) * radius,
            Math.sin(az) * Math.cos(el) * radius);
    }

    /** Плавный переход: у горизонта прозрачно, к зениту насыщенный цвет. */
    private static void gradient(Vec3d center, int rgb, float strength) {
        int rings = 10, sides = 24;
        for (int r = 0; r < rings; r++) {
            double low = 0.12 + (Math.PI / 2 - 0.12) * r / rings;
            double high = 0.12 + (Math.PI / 2 - 0.12) * (r + 1) / rings;
            float alpha = (float) (0.55 * strength * Math.pow((r + 0.5) / rings, 0.8));
            for (int s = 0; s < sides; s++) {
                double a = Math.PI * 2 * s / sides, b = Math.PI * 2 * (s + 1) / sides;
                Solid.quad(dome(center, a, low, 100), dome(center, b, low, 100),
                    dome(center, b, high, 100), dome(center, a, high, 100), rgb, alpha / 2);
            }
        }
    }
}
