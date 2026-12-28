package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/** Пиксельная волна по верхушкам блоков от прыжка и приземления. Только визуал. */
public class JumpWave {
    public static boolean enabled = true;
    public static int radius = 6;    // блоков
    public static int hue = 200;     // градусы
    public static boolean themeColor = false;
    public static int duration = 900; // мс
    public static final String[] STYLES = {"Всё вместе", "Пиксели", "Кольца", "Фонтан искр"};
    public static int style = 0;

    private static final int PIXELS = 4; // пикселей на сторону блока

    /** Верх одного блока под волной. Высота запоминается один раз, в момент прыжка. */
    private record Tile(int x, int z, double top) {}
    private record Wave(Vec3d center, long start, List<Tile> tiles, double reach) {}

    private static final List<Wave> WAVES = new ArrayList<>();
    private static boolean wasOnGround = true;

    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            WAVES.clear();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        var player = client.player;
        boolean onGround = player.isOnGround();
        if (enabled && Boost.level() < 3 && !player.getAbilities().flying && !player.isTouchingWater()) {
            if (wasOnGround && !onGround && player.getVelocity().y > 0.2) {
                add(client.world, new Vec3d(player.getX(), player.getY(), player.getZ()), radius);
            } else if (!wasOnGround && onGround) {
                add(client.world, new Vec3d(player.getX(), player.getY(), player.getZ()), radius * 0.6);
            }
        }
        wasOnGround = onGround;
    }

    private static void add(ClientWorld world, Vec3d center, double reach) {
        List<Tile> tiles = new ArrayList<>();
        int cx = (int) Math.floor(center.x), cy = (int) Math.floor(center.y), cz = (int) Math.floor(center.z);
        int r = (int) Math.ceil(reach);
        for (int x = cx - r; x <= cx + r; x++) {
            for (int z = cz - r; z <= cz + r; z++) {
                if (Math.hypot(x + 0.5 - center.x, z + 0.5 - center.z) > reach + 0.7) {
                    continue;
                }
                // Ищем ближайшую сверху вниз поверхность, на которой можно стоять.
                for (int y = cy + 1; y >= cy - 4; y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    VoxelShape shape = world.getBlockState(pos).getCollisionShape(world, pos);
                    if (!shape.isEmpty()) {
                        if (world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
                            tiles.add(new Tile(x, z, y + shape.getMax(Direction.Axis.Y)));
                        }
                        break;
                    }
                }
            }
        }
        WAVES.add(new Wave(center, System.currentTimeMillis(), tiles, reach));
        if (WAVES.size() > 3) {
            WAVES.remove(0);
        }
    }

    public static void render() {
        long now = System.currentTimeMillis();
        WAVES.removeIf(wave -> now - wave.start() > duration);
        int base = themeColor ? HitParticles.color()
            : java.awt.Color.HSBtoRGB(hue / 360f, 0.75f, 1f) & 0xFFFFFF;
        boolean lite = Polish.lite();
        int pixels = lite ? 2 : PIXELS;
        double size = 1.0 / pixels;

        for (Wave wave : WAVES) {
            double p = (now - wave.start()) / (double) duration;
            double front = (wave.reach() + 0.6) * (1 - Math.pow(1 - p, 2.2)); // быстро, потом плавно
            double fade = 1 - p * p;
            double grow = 1 - Math.pow(1 - p, 3);
            int ringFade = (int) (255 * Math.pow(1 - p, 1.3));
            Glow.ring(wave.center().add(0, 0.06, 0), 0.3 + wave.reach() * 0.75 * grow, ringFade << 24 | base & 0xFFFFFF);
            Glow.ring(wave.center().add(0, 0.09, 0), 0.15 + wave.reach() * 0.42 * grow, ringFade << 24 | 0xFFFFFF);
            if (p < 0.3) {
                Glow.star(wave.center().add(0, 0.25, 0), 0.16 * (1 - p / 0.3), 0xFF000000 | base);
            }
            if (style == 0 || style == 2) {
                rings(wave, p, base);
            }
            if (style == 0 || style == 3) {
                fountain(wave, (now - wave.start()) / 1000.0, p, base);
            }
            if (style > 1) {
                continue;
            }
            for (Tile tile : wave.tiles()) {
                double far = Math.hypot(tile.x() + 0.5 - wave.center().x, tile.z() + 0.5 - wave.center().z);
                if (far > front + 1 || far < front - 2.6) {
                    continue;
                }
                for (int i = 0; i < pixels; i++) {
                    for (int j = 0; j < pixels; j++) {
                        double x = tile.x() + i * size, z = tile.z() + j * size;
                        double behind = front - Math.hypot(x + size / 2 - wave.center().x,
                            z + size / 2 - wave.center().z);
                        // яркий гребень впереди и мягкий хвост за ним
                        if (behind < -0.3 || behind > 1.8) {
                            continue;
                        }
                        double glow = behind < 0 ? 1 + behind / 0.3 : Math.pow(1 - behind / 1.8, 1.6);
                        double y = tile.top() + 0.012 + 0.22 * Math.pow(glow, 3) * fade; // гребень приподнимается
                        int rgb = Solid.mix(base, 0xFFFFFF, Math.pow(glow, 4) * 0.8);
                        float alpha = (float) (glow * fade * ((i + j) % 2 == 0 ? 0.85 : 0.65));
                        double gap = size * 0.07;
                        Solid.quad(new Vec3d(x + gap, y, z + gap), new Vec3d(x + size - gap, y, z + gap),
                            new Vec3d(x + size - gap, y, z + size - gap), new Vec3d(x + gap, y, z + size - gap),
                            rgb, alpha);
                    }
                }
            }
        }
    }

    /** Три гладких кольца догоняют друг друга, у каждого мягкое свечение. */
    private static void rings(Wave wave, double p, int base) {
        for (int n = 0; n < 3; n++) {
            double q = p * 1.35 - n * 0.14;
            if (q <= 0 || q >= 1) {
                continue;
            }
            double r = 0.2 + wave.reach() * 0.7 * (1 - Math.pow(1 - q, 3));
            double y = wave.center().y + 0.05 + 0.35 * Math.sin(Math.PI * q) * n / 2.0;
            float fade = (float) Math.pow(1 - q, 1.4);
            int rgb = Solid.mix(base, 0xFFFFFF, n * 0.3);
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                Vec3d from = wave.center().add(Math.cos(a) * r, y - wave.center().y, Math.sin(a) * r);
                Vec3d to = wave.center().add(Math.cos(b) * r, y - wave.center().y, Math.sin(b) * r);
                Lines.line(from, to, rgb, fade * 0.25f, 11f);
                Lines.line(from, to, Solid.mix(rgb, 0xFFFFFF, 0.6), fade, 2.5f);
            }
        }
    }

    /** Искры взлетают дугой, оставляют хвост и падают обратно. */
    private static void fountain(Wave wave, double t, double p, int base) {
        int count = Polish.lite() ? 10 : 24;
        for (int i = 0; i < count; i++) {
            double a = i * 2.399963; // золотой угол: без одинаковых лучей
            double out = 1.2 + (i % 5) * 0.35;
            double rise = 3.2 + (i % 7) * 0.3;
            Vec3d head = arc(wave.center(), a, out, rise, t);
            Vec3d tail = arc(wave.center(), a, out, rise, Math.max(0, t - 0.07));
            float fade = (float) (1 - p * p);
            int rgb = Solid.mix(base, 0xFFFFFF, i % 3 * 0.35);
            Lines.line(tail, head, rgb, fade * 0.3f, 9f);
            Lines.line(tail, head, Solid.mix(rgb, 0xFFFFFF, 0.6), fade, 3f);
        }
    }

    private static Vec3d arc(Vec3d c, double a, double out, double rise, double t) {
        return c.add(Math.cos(a) * out * t, Math.max(0.02, rise * t - 4.5 * t * t), Math.sin(a) * out * t);
    }
}
