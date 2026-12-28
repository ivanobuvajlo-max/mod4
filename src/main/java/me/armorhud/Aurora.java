package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Северное сияние: три волнистые «занавески» из полупрозрачных линий. */
public class Aurora {
    public static boolean enabled = false;
    public static boolean onlyNight = true;

    private static final int COLUMNS = 56;
    private static final int STEPS = 5;
    private static final int[][] COLORS = {
        {0x3DFFB0, 0x3D7BFF}, {0x3DE0FF, 0x9B4DFF}, {0x7CFF6B, 0x3DE0FF}
    };

    public static void render(MinecraftClient client, float delta) {
        if (!enabled || Boost.level() == 3 || client.world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        float strength = 1f;
        if (onlyNight) {
            // Плавно появляется после заката и гаснет перед рассветом.
            long day = client.world.getTimeOfDay() % 24000;
            strength = Math.max(0f, Math.min(1f, Math.min(day - 12500, 23500 - day) / 1000f));
            if (strength <= 0f) {
                return;
            }
        }
        // Следует за игроком по горизонтали, поэтому кажется очень далёким.
        Vec3d player = client.player.getLerpedPos(delta);
        double time = System.currentTimeMillis() / 2600.0;

        for (int curtain = 0; curtain < 3; curtain++) {
            for (int i = 0; i < COLUMNS; i++) {
                double t = i / (double) (COLUMNS - 1);
                double angle = -2.3 + curtain * 1.35 + t * 1.9;
                double radius = 72 + 9 * Math.sin(t * 9 + time + curtain * 2);
                double x = player.x + Math.cos(angle) * radius;
                double z = player.z + Math.sin(angle) * radius;
                double base = player.y + 30 + curtain * 6 + 5 * Math.sin(t * 6 - time * 1.4 + curtain);
                double height = 16 + 8 * Math.sin(t * 13 + time * 2.1 + curtain);
                // Края занавески мягко растворяются, по ней бегут яркие полосы.
                double fade = Math.sin(Math.PI * t) * (0.7 + 0.3 * Math.sin(t * 31 - time * 3));

                for (int step = 0; step < STEPS; step++) {
                    double low = step / (double) STEPS;
                    double high = (step + 1) / (double) STEPS;
                    float alpha = (float) (fade * strength * 0.5 * (1 - low));
                    Lines.line(new Vec3d(x, base + height * low, z), new Vec3d(x, base + height * high, z),
                        mix(COLORS[curtain][0], COLORS[curtain][1], low), alpha, 10f);
                }
            }
        }
    }

    private static int mix(int from, int to, double t) {
        int red = (int) (((from >> 16) & 255) * (1 - t) + ((to >> 16) & 255) * t);
        int green = (int) (((from >> 8) & 255) * (1 - t) + ((to >> 8) & 255) * t);
        int blue = (int) ((from & 255) * (1 - t) + (to & 255) * t);
        return red << 16 | green << 8 | blue;
    }
}
