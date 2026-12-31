package me.armorhud;

import me.armorhud.core.ThemeEngine;
import me.armorhud.render.AnimationEngine;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;

/** JumpCircles: пять стилей волн на земле (аддитивное свечение). */
public class JumpWave {
    public static boolean enabled = true;
    public static int radius = 18;    // десятые доли блока: 18 = 1.8
    public static int hue = 200;      // градусы
    public static boolean themeColor = true;
    public static int duration = 900; // мс
    public static final String[] STYLES = {"Pulse", "Vortex", "Double Ring", "Shockwave", "Hexagon"};
    public static int style = 0;
    public static int fadeSpeed = 100; // %, больше — круг гаснет раньше

    /** Кольцевой буфер: не больше четырёх волн, новая вытесняет самую старую. */
    private static final int MAX = 4;
    private static final double[] X = new double[MAX], Y = new double[MAX], Z = new double[MAX], REACH = new double[MAX];
    private static final long[] START = new long[MAX];
    private static int head;
    private static int size;
    private static boolean wasOnGround = true;
    public static void tick(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            size = 0;
            return;
        }
        if (client.isPaused()) {
            return;
        }
        var player = client.player;
        boolean onGround = player.isOnGround();
        if (enabled && Boost.level() < 3 && !player.getAbilities().flying && !player.isTouchingWater()) {
            if (wasOnGround && !onGround && player.getVelocity().y > 0.2) {
                // Отрыв: берём прошлую высоту, иначе круг повиснет над землёй.
                add(player.getX(), player.lastY, player.getZ(), radius / 10.0);
            } else if (!wasOnGround && onGround) {
                add(player.getX(), player.getY(), player.getZ(), radius / 10.0 * 0.6);
            }
        }
        wasOnGround = onGround;
    }

    private static void add(double x, double y, double z, double reach) {
        if (size == MAX) {
            head = (head + 1) % MAX;
            size--;
        }
        int at = (head + size) % MAX;
        X[at] = x;
        Y[at] = y;
        Z[at] = z;
        REACH[at] = reach;
        START[at] = System.currentTimeMillis();
        size++;
    }

    public static boolean runes = true;
    public static boolean echo = true; // второй контур, поднимающийся над землёй
    private static net.minecraft.client.render.RenderLayer runeLayer;

    /** Узорный обод, встречный внутренний слой и искры по краю поверх выбранного стиля. */
    private static void decorate(long now, int a, int c) {
        if (!runes || Polish.lite()) {
            return;
        }
        if (runeLayer == null) {
            runeLayer = net.minecraft.client.render.RenderLayers.energySwirl(
                me.armorhud.render.ProceduralTextures.runes(), 0f, 0f);
        }
        BufferBuilder b = Fx.begin();
        BufferBuilder sparks = null;
        double time = (now % 100_000) / 1000.0;
        for (int n = 0; n < size; n++) {
            int i = (head + n) % MAX;
            float p = Math.max(0f, Math.min(1f, (now - START[i]) / (float) duration));
            double r = REACH[i] * (0.15 + 0.85 * (1 - Math.pow(2, -10 * p)));
            double k = alpha(p);
            disc(b, X[i], Y[i] + 0.042, Z[i], r, time * 0.9 + p * 2, a, k * 0.8);
            disc(b, X[i], Y[i] + 0.046, Z[i], r * 0.6, -time * 1.4 - p * 3, c, k * 0.65);
        }
        Fx.end(b, runeLayer);
        sparks = Fx.begin();
        for (int n = 0; n < size; n++) {
            int i = (head + n) % MAX;
            float p = Math.max(0f, Math.min(1f, (now - START[i]) / (float) duration));
            double r = REACH[i] * (0.15 + 0.85 * (1 - Math.pow(2, -10 * p)));
            for (int s = 0; s < 18; s++) {
                double seed = (s * 0.618034) % 1.0, at = s * Math.PI / 9 + seed;
                double rise = p * (0.25 + 0.6 * seed);
                double twinkle = 0.65 + 0.35 * Math.sin(time * 18 + s * 2.1);
                Fx.sprite(sparks, X[i] + Math.cos(at) * r, Y[i] + 0.05 + rise, Z[i] + Math.sin(at) * r,
                    0.045 * (1 - p * 0.6), 0, s % 2 == 0 ? a : c, alpha(p) * twinkle);
            }
        }
        Fx.end(sparks, Fx.soft());
    }

    private static void disc(BufferBuilder b, double x, double y, double z, double r, double turn, int rgb, double k) {
        double cos = Math.cos(turn) * r, sin = Math.sin(turn) * r;
        Fx.v(b, x - cos + sin, y, z - sin - cos, 0, 0, rgb, k);
        Fx.v(b, x - cos - sin, y, z - sin + cos, 0, 1, rgb, k);
        Fx.v(b, x + cos - sin, y, z + sin + cos, 1, 1, rgb, k);
        Fx.v(b, x + cos + sin, y, z + sin - cos, 1, 0, rgb, k);
    }

    public static void render() {
        long now = System.currentTimeMillis();
        while (size > 0 && now - START[head] > duration) {
            head = (head + 1) % MAX;
            size--;
        }
        if (size == 0) {
            return;
        }
        int a = themeColor ? ThemeEngine.primaryColor() & 0xFFFFFF
            : java.awt.Color.HSBtoRGB(hue / 360f, 0.8f, 1f) & 0xFFFFFF;
        int c = themeColor ? ThemeEngine.secondaryColor() & 0xFFFFFF : Solid.mix(a, 0xFFFFFF, 0.55);
        double time = (now % 100_000) / 1000.0;
        boolean glow = Glow.on() && !Polish.lite();
        int steps = Polish.lite() ? 32 : 64;
        BufferBuilder b = Fx.begin();
        for (int n = 0; n < size; n++) {
            int i = (head + n) % MAX;
            float p = Math.max(0f, Math.min(1f, (now - START[i]) / (float) duration));
            double grow = p >= 1f ? 1 : 1 - Math.pow(2, -10 * p); // easeOutExpo
            double r = REACH[i] * (0.15 + 0.85 * grow);
            if (Glow.outOfView(X[i], Y[i], Z[i], r * 2)) {
                continue;
            }
            double k = alpha(p);
            double x = X[i], y = Y[i] + 0.035, z = Z[i];
            switch (style) {
                case 1 -> { // Vortex: три слоя сегментов, раскрутка с торможением
                    double turn = grow * 3.2 + time * 0.8;
                    for (int s = 0; s < 6; s++) {
                        double from = turn + s * Math.PI / 3;
                        ring(b, x, y, z, r, 0.07, k, from, 0.75, 10, a, c, time, glow);
                    }
                    for (int s = 0; s < 12; s++) {
                        ring(b, x, y + 0.004, z, r * 0.76, 0.1, k * 0.7, -turn * 1.4 + s * Math.PI / 6, 0.22, 3, c, a, time, false);
                    }
                    for (int s = 0; s < 3; s++) {
                        ring(b, x, y + 0.008, z, r * 0.52, 0.04, k, turn * 0.7 + s * Math.PI * 2 / 3, 1.5, 16, a, c, time, glow);
                    }
                }
                case 2 -> { // Double Ring: два кольца с разной скоростью
                    double slow = REACH[i] * (0.1 + 0.7 * AnimationEngine.easeOutCubic(p));
                    ring(b, x, y, z, r, 0.07, k, 0, Math.PI * 2, steps, a, c, time * 3, glow);
                    ring(b, x, y + 0.008, z, slow, 0.06, k * 0.85, 0, Math.PI * 2, steps, c, a, -time * 3, glow);
                }
                case 3 -> { // Shockwave: стенка света поднимается и растворяется
                    double lift = grow * 0.35;
                    double wall = 0.45 * (1 - p * 0.6);
                    Fx.band(b, x, y + lift, z, r, 0, k * 0.85, r * 1.05, wall, 0, 0, Math.PI * 2, steps, a, c, time * 2);
                    ring(b, x, y + lift, z, r, 0.08, k, 0, Math.PI * 2, steps, a, c, time * 2, glow);
                    Fx.band(b, x, y, z, r * 0.45, 0, 0, r, lift, k * 0.3, 0, Math.PI * 2, steps, c, a, time * 2);
                }
                case 4 -> { // Hexagon
                    double turn = grow * 1.6 + time * 0.5;
                    Fx.band(b, x, y, z, r * 0.3, 0, 0, r, 0, k * 0.35, turn, Math.PI * 2, 6, a, c, turn);
                    ring(b, x, y + 0.004, z, r, 0.07, k, turn, Math.PI * 2, 6, a, c, time * 2, glow);
                    ring(b, x, y + 0.008, z, r * 0.6, 0.05, k * 0.6, -turn, Math.PI * 2, 6, c, a, time * 2, false);
                }
                default -> { // Pulse: мягкая заливка внутрь и яркая внешняя кромка
                    Fx.band(b, x, y, z, r * 0.45, 0, 0, r, 0, k * 0.55, 0, Math.PI * 2, steps, a, c, time * 2);
                    ring(b, x, y + 0.004, z, r, 0.09, k, 0, Math.PI * 2, steps, a, c, time * 2, glow);
                }
            }
            if (echo && !Polish.lite()) {
                echo(b, x, y, z, REACH[i], p, k, a, c, time);
            }
        }
        Fx.end(b, Fx.solid());
        decorate(now, a, c);
    }

    /** Отблески волн на земле для DynamicLight. */
    static void lights() {
        long now = System.currentTimeMillis();
        int rgb = themeColor ? ThemeEngine.primaryColor() & 0xFFFFFF
            : java.awt.Color.HSBtoRGB(hue / 360f, 0.8f, 1f) & 0xFFFFFF;
        for (int n = 0; n < size; n++) {
            int i = (head + n) % MAX;
            float p = (now - START[i]) / (float) duration;
            if (p < 1f) {
                double grow = 1 - Math.pow(2, -10 * Math.max(0f, p));
                DynamicLight.spot(X[i], Y[i] + 0.05, Z[i], REACH[i] * (0.6 + 1.1 * grow), rgb, 0.42 * alpha(Math.max(0f, p)));
            }
        }
    }

    /** Полупрозрачный контур: всплывает, расширяется с easeOutExpo и слегка «дрожит» волной. */
    private static void echo(BufferBuilder b, double x, double y, double z, double reach, float p, double k,
            int a, int c, double time) {
        double grow = p >= 1f ? 1 : 1 - Math.pow(2, -10 * p);
        double r = reach * (0.1 + 1.1 * grow);
        double lift = 0.06 + 0.55 * grow;
        double warp = 1 - p;
        int steps = 64;
        double px = 0, py = 0, pz = 0, ux = 0, uz = 0;
        for (int s = 0; s <= steps; s++) {
            double angle = s * Math.PI * 2 / steps;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double wave = Math.sin(angle * 6 + time * 9);
            double rr = r * (1 + 0.05 * warp * wave);
            double nx = x + cos * rr, ny = y + lift + 0.07 * warp * wave, nz = z + sin * rr;
            if (s > 0) {
                int rgb = Solid.mix(a, c, 0.5 - 0.5 * cos);
                // мягкая «юбка» вниз и тонкая яркая кромка
                Fx.p(b, px, py, pz, rgb, k * 0.45);
                Fx.p(b, px, py - 0.18, pz, rgb, 0);
                Fx.p(b, nx, ny - 0.18, nz, rgb, 0);
                Fx.p(b, nx, ny, nz, rgb, k * 0.45);
                Fx.p(b, px - ux * 0.06, py, pz - uz * 0.06, rgb, 0);
                Fx.p(b, px, py, pz, rgb, k * 0.55);
                Fx.p(b, nx, ny, nz, rgb, k * 0.55);
                Fx.p(b, nx - cos * 0.06, ny, nz - sin * 0.06, rgb, 0);
            }
            px = nx;
            py = ny;
            pz = nz;
            ux = cos;
            uz = sin;
        }
    }

    /** Неоновая линия на земле: яркая середина и мягкие края, при Bloom — широкий ореол. */
    private static void ring(BufferBuilder b, double x, double y, double z, double r, double w, double k,
            double from, double sweep, int steps, int a, int c, double flow, boolean glow) {
        Fx.band(b, x, y, z, Math.max(0, r - w), 0, 0, r, 0, k, from, sweep, steps, a, c, flow);
        Fx.band(b, x, y, z, r, 0, k, r + w * 0.6, 0, 0, from, sweep, steps, a, c, flow);
        if (glow) {
            double wide = k * 0.2 * Math.min(1.2, BloomFx.level());
            Fx.band(b, x, y - 0.003, z, Math.max(0, r - w * 4), 0, 0, r, 0, wide, from, sweep, steps, a, c, flow);
            Fx.band(b, x, y - 0.003, z, r, 0, wide, r + w * 3, 0, 0, from, sweep, steps, a, c, flow);
        }
    }

    /** Яркость по прожитой доле: держится и мягко сходит на нет. */
    private static float alpha(float p) {
        float q = Math.max(0f, Math.min(1f, p * fadeSpeed / 100f));
        return (1f - q * q * (3f - 2f * q)) * Math.min(1f, p * 10f);
    }
}
