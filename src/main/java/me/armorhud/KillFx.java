package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.math.Vec3d;

/** Плавные эффекты убийства из линий: разлом, спирали душ и взрыв печати. */
public class KillFx {
    private record Burst(Vec3d pos, double height, int type, long start) {}
    private static final List<Burst> LIST = new ArrayList<>();
    private static final long LIFE = 1400;
    private static final double TAU = Math.PI * 2;

    public static void add(Vec3d pos, double height, int type) {
        LIST.add(new Burst(pos, height, type, System.currentTimeMillis()));
    }

    public static void render() {
        if (LIST.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        LIST.removeIf(f -> now - f.start() > LIFE);
        for (int index = 0; index < LIST.size(); index++) {
            Burst f = LIST.get(index);
            double p = (now - f.start()) / (double) LIFE;
            double out = 1 - Math.pow(1 - p, 3);          // быстро раскрывается
            float fade = (float) Math.min(1, (1 - p) * 2); // и мягко гаснет
            switch (f.type()) {
                case 0 -> portal(f, out, fade);
                case 1 -> souls(f, p, fade);
                case 2 -> seal(f, out, fade);
                default -> storm(f, now - f.start(), p, fade);
            }
        }
    }

    /** Световой столб, молния, вспышка и осколки в цветах темы. Всё из номера убийства, без объектов. */
    private static void storm(Burst f, long age, double p, float fade) {
        int a = me.armorhud.core.ThemeEngine.primaryColor() & 0xFFFFFF;
        int c = me.armorhud.core.ThemeEngine.secondaryColor() & 0xFFFFFF;
        double x = f.pos().x, y = f.pos().y, z = f.pos().z, mid = y + f.height() * 0.5;
        double out = 1 - Math.pow(2, -10 * p);
        double strike = Math.max(0, 1 - age / 650.0);

        BufferBuilder b = Fx.begin();
        if (strike > 0) {
            Fx.seg(b, x, y, z, x, y + 8, z, 0.7 * strike, 0.3 * strike, a, c, strike * 0.55, 0);
            Fx.seg(b, x, y, z, x, y + 8, z, 0.16 * strike, 0.05 * strike, 0xFFFFFF, c, strike, 0);
            long flicker = f.start() + age / 60; // форма молнии меняется каждые 60 мс
            double px = x, py = y, pz = z;
            for (int i = 1; i <= 14; i++) {
                double nx = x + (rnd(flicker * 31 + i) - 0.5) * 0.9, ny = y + i * 0.55;
                double nz = z + (rnd(flicker * 57 + i) - 0.5) * 0.9;
                Fx.seg(b, px, py, pz, nx, ny, nz, 0.14, 0.14, a, a, strike * 0.7, strike * 0.7);
                Fx.seg(b, px, py, pz, nx, ny, nz, 0.035, 0.035, 0xFFFFFF, 0xFFFFFF, strike, strike);
                px = nx;
                py = ny;
                pz = nz;
            }
        }
        Fx.band(b, x, y + 0.05, z, 0.2 + 1.6 * out, 0, 0, 0.45 + 2.0 * out, 0, fade * 0.7, 0, TAU, 48, a, c, p * 6);
        // Осколки: разлёт с торможением и падением, вытянуты вдоль движения.
        for (int i = 0; i < 30; i++) {
            long seed = f.start() * 13 + i;
            double angle = rnd(seed) * TAU, up = rnd(seed + 101) * 1.6 - 0.3, speed = 1.1 + rnd(seed + 211) * 1.4;
            double vx = Math.cos(angle) * speed, vz = Math.sin(angle) * speed, vy = up * speed * 0.8;
            double back = Math.max(0, p - 0.07), was = 1 - Math.pow(2, -10 * back);
            int rgb = i % 2 == 0 ? a : c;
            Fx.seg(b, x + vx * was, mid + vy * was - back * back * 1.8, z + vz * was,
                x + vx * out, mid + vy * out - p * p * 1.8, z + vz * out,
                0.008, 0.06 * (1 - p), rgb, rgb, 0, fade);
        }
        Fx.end(b, Fx.solid());

        double flash = Math.max(0, 1 - age / 220.0);
        if (flash > 0) {
            BufferBuilder glow = Fx.begin();
            Fx.sprite(glow, x, mid, z, 0.8 + 1.8 * (1 - flash), 0, a, flash * flash);
            Fx.sprite(glow, x, mid, z, 0.35 + 0.7 * (1 - flash), 0, 0xFFFFFF, flash * flash);
            Fx.end(glow, Fx.soft());
        }
    }

    private static double rnd(long n) {
        long v = n * 0x9E3779B97F4A7C15L;
        return ((v ^ v >>> 29) >>> 40) / (double) (1 << 24);
    }

    private static void portal(Burst f, double out, float fade) {
        double cx = f.pos().x, cy = f.pos().y + f.height() / 2, cz = f.pos().z;
        for (int arm = 0; arm < 5; arm++) {
            double px = cx, py = cy, pz = cz;
            for (int i = 1; i <= 18; i++) {
                double t = i / 18.0;
                double a = arm * TAU / 5 + t * 3.2 - out * 4;
                double r = t * 1.3 * Math.sin(Math.PI * Math.min(1, out * 0.9 + 0.05));
                double x = cx + Math.cos(a) * r, y = cy + (t - 0.5) * out * 0.8, z = cz + Math.sin(a) * r;
                glow(px, py, pz, x, y, z, 0xA93CFF, fade * (float) (1 - t * 0.6));
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    private static void souls(Burst f, double p, float fade) {
        for (int k = 0; k < 6; k++) {
            double px = 0, py = 0, pz = 0;
            for (int i = 0; i <= 14; i++) {
                double t = p * 1.3 - i * 0.022;
                if (t < 0) {
                    break;
                }
                double a = k * TAU / 6 + t * 5;
                double r = 0.25 + 0.6 * Math.sin(Math.PI * Math.min(1, t));
                double x = f.pos().x + Math.cos(a) * r, y = f.pos().y + t * 2.6, z = f.pos().z + Math.sin(a) * r;
                if (i > 0) {
                    glow(px, py, pz, x, y, z, 0x52F5E0, fade * (1 - i / 15f));
                }
                px = x;
                py = y;
                pz = z;
            }
        }
    }

    private static void seal(Burst f, double out, float fade) {
        double cx = f.pos().x, cy = f.pos().y + 0.06, cz = f.pos().z;
        double r = 0.3 + 1.5 * out;
        for (int i = 0; i < 40; i++) {
            double a = (i / 40.0 + out * 0.2) * TAU, b = ((i + 1) / 40.0 + out * 0.2) * TAU;
            glow(cx + Math.cos(a) * r, cy, cz + Math.sin(a) * r, cx + Math.cos(b) * r, cy, cz + Math.sin(b) * r,
                0xFFC24A, fade);
        }
        for (int i = 0; i < 5; i++) {
            double a = (i / 5.0 + out * 0.2) * TAU, b = ((i + 2) / 5.0 + out * 0.2) * TAU;
            double x = cx + Math.cos(a) * r, z = cz + Math.sin(a) * r;
            glow(x, cy, z, cx + Math.cos(b) * r, cy, cz + Math.sin(b) * r, 0xFFC24A, fade);
            glow(x, cy, z, x, cy + f.height() * out, z, 0xFFF0C0, fade * 0.8f);
        }
    }

    private static void glow(double ax, double ay, double az, double bx, double by, double bz,
            int rgb, float alpha) {
        Lines.line(ax, ay, az, bx, by, bz, rgb, alpha * 0.25f, 12f);
        Lines.line(ax, ay, az, bx, by, bz, rgb, alpha, 3f);
    }

    static void clear() {
        LIST.clear();
    }
}
