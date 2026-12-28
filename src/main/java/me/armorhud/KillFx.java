package me.armorhud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.math.Vec3d;

/** Плавные эффекты убийства из линий: разлом, спирали душ и взрыв печати. */
public class KillFx {
    private record Fx(Vec3d pos, double height, int type, long start) {}
    private static final List<Fx> LIST = new ArrayList<>();
    private static final long LIFE = 1400;
    private static final double TAU = Math.PI * 2;

    public static void add(Vec3d pos, double height, int type) {
        LIST.add(new Fx(pos, height, type, System.currentTimeMillis()));
    }

    public static void render() {
        long now = System.currentTimeMillis();
        LIST.removeIf(f -> now - f.start() > LIFE);
        for (Fx f : LIST) {
            double p = (now - f.start()) / (double) LIFE;
            double out = 1 - Math.pow(1 - p, 3);          // быстро раскрывается
            float fade = (float) Math.min(1, (1 - p) * 2); // и мягко гаснет
            switch (f.type()) {
                case 0 -> portal(f, out, fade);
                case 1 -> souls(f, p, fade);
                default -> seal(f, out, fade);
            }
        }
    }

    private static void portal(Fx f, double out, float fade) {
        Vec3d c = f.pos().add(0, f.height() / 2, 0);
        for (int arm = 0; arm < 5; arm++) {
            Vec3d previous = c;
            for (int i = 1; i <= 18; i++) {
                double t = i / 18.0;
                double a = arm * TAU / 5 + t * 3.2 - out * 4;
                double r = t * 1.3 * Math.sin(Math.PI * Math.min(1, out * 0.9 + 0.05));
                Vec3d next = c.add(Math.cos(a) * r, (t - 0.5) * out * 0.8, Math.sin(a) * r);
                glow(previous, next, 0xA93CFF, fade * (float) (1 - t * 0.6));
                previous = next;
            }
        }
    }

    private static void souls(Fx f, double p, float fade) {
        for (int k = 0; k < 6; k++) {
            Vec3d previous = null;
            for (int i = 0; i <= 14; i++) {
                double t = p * 1.3 - i * 0.022;
                if (t < 0) {
                    break;
                }
                double a = k * TAU / 6 + t * 5;
                double r = 0.25 + 0.6 * Math.sin(Math.PI * Math.min(1, t));
                Vec3d next = f.pos().add(Math.cos(a) * r, t * 2.6, Math.sin(a) * r);
                if (previous != null) {
                    glow(previous, next, 0x52F5E0, fade * (1 - i / 15f));
                }
                previous = next;
            }
        }
    }

    private static void seal(Fx f, double out, float fade) {
        Vec3d c = f.pos().add(0, 0.06, 0);
        double r = 0.3 + 1.5 * out;
        for (int i = 0; i < 40; i++) {
            glow(ring(c, r, i / 40.0 + out * 0.2), ring(c, r, (i + 1) / 40.0 + out * 0.2), 0xFFC24A, fade);
        }
        for (int i = 0; i < 5; i++) {
            Vec3d a = ring(c, r, i / 5.0 + out * 0.2);
            glow(a, ring(c, r, (i + 2) / 5.0 + out * 0.2), 0xFFC24A, fade);
            glow(a, a.add(0, f.height() * out, 0), 0xFFF0C0, fade * 0.8f);
        }
    }

    private static Vec3d ring(Vec3d c, double r, double turn) {
        return c.add(Math.cos(turn * TAU) * r, 0, Math.sin(turn * TAU) * r);
    }

    private static void glow(Vec3d a, Vec3d b, int rgb, float alpha) {
        Lines.line(a, b, rgb, alpha * 0.25f, 12f);
        Lines.line(a, b, rgb, alpha, 3f);
    }
}
