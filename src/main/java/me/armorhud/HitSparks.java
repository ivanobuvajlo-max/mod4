package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.mixin.CameraAccessor;
import me.armorhud.render.ProceduralTextures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

/**
 * HitParticles: аккуратные светящиеся искры при ударах и критах с отскоком от блоков.
 * Частицы лежат в пуле из примитивов: за кадр не создаются объекты на каждую частицу.
 */
public class HitSparks {
    public static final String[] STYLES = {"Sparks", "Orbs", "Stars", "Shards", "Bloom Flash", "Dust", "Energy Voxels", "Sakura Crystals", "Spiral Sparks", "Plasma Rings"};
    public static int style = 0;
    /** Сколько искр за удар (крит даёт ещё 2). */
    public static int amount = 12;

    /** Светящиеся звёздочки поверх любой формы частиц. */
    public static boolean stars = true;

    private static final int SPARK = 0, STAR = 1, ORB = 2, SHARD = 3, GLINT = 4, DOT = 5;
    private static final int[] TYPES = {SPARK, ORB, STAR, SHARD, DOT, SPARK, SHARD, SHARD, SPARK, ORB};
    private static final long GLINT_LIFE = 520;
    private static final int LIMIT = 240;
    public static final int WEAK = 0, NORMAL = 1, CRIT = 2;
    private static final long LIFE = 600, WEAK_LIFE = 250, CRIT_LIFE = 700;
    private static final long RING_LIFE = 320;
    private static final double CRIT_DRAG = 4.5;
    private static final int[] KIND = new int[LIMIT];
    private static final double GRAVITY = 11.0;
    private static final double DRAG = 1.6;
    private static final double RESTITUTION = 0.42;

    private static final double[] X = new double[LIMIT], Y = new double[LIMIT], Z = new double[LIMIT];
    private static final double[] VX = new double[LIMIT], VY = new double[LIMIT], VZ = new double[LIMIT];
    private static final double[] SIZE = new double[LIMIT], SPIN = new double[LIMIT];
    private static final long[] BORN = new long[LIMIT];
    private static final int[] TYPE = new int[LIMIT];
    private static final long[] LIFE_OF = new long[LIMIT];
    private static int next;
    private static final long[] CELL = new long[LIMIT];
    private static final double[] CELL_TOP = new double[LIMIT];

    private static final int RINGS = 6;
    private static final double[] RX = new double[RINGS], RY = new double[RINGS], RZ = new double[RINGS];
    private static final long[] RBORN = new long[RINGS];
    private static final boolean[] RCRIT = new boolean[RINGS];
    private static int nextRing;

    private static RenderLayer shapeLayer, haloLayer, starLayer;
    private static final BlockPos.Mutable BLOCK = new BlockPos.Mutable();
    private static long lastFrame = System.nanoTime();
    private static long aliveUntil;
    // Оси камеры для текущего кадра.
    private static float rightX, rightZ, upX, upY, upZ, fwdX, fwdY, fwdZ;

    /** Акцент крита: золотой, а если эффекты уже золотые — малиновый. */
    static int critColor() {
        return HitParticles.color() == 0xFFC933 ? 0xFF4D6D : 0xFFD24A;
    }

    public static void burst(Entity target, int kind) {
        Vec3d center = target.getBoundingBox().getCenter();
        long now = System.currentTimeMillis();
        boolean weak = kind == WEAK, crit = kind == CRIT;
        if (!weak) {
            RX[nextRing] = center.x;
            RY[nextRing] = center.y;
            RZ[nextRing] = center.z;
            RBORN[nextRing] = now;
            RCRIT[nextRing] = crit;
            nextRing = (nextRing + 1) % RINGS;
        }
        int count = weak ? 4 : (Polish.lite() ? Math.min(amount, 10) : amount) + (crit ? 8 : 0) + (!weak && style == 4 ? 10 : 0);
        for (int i = 0; i < count; i++) {
            int type = weak ? SPARK : TYPES[style];
            double angle = Math.random() * Math.PI * 2;
            // Крит: быстрый старт, сильное сопротивление гасит скорость (ease-out).
            double speed = (1.6 + Math.random() * 1.8) * (crit ? 2.4 : weak ? 0.6 : 1);
            int k = next;
            next = (next + 1) % LIMIT;
            X[k] = center.x;
            Y[k] = center.y;
            Z[k] = center.z;
            double vx = Math.cos(angle) * speed;
            double vz = Math.sin(angle) * speed;
            if (!weak && style == 8) { // spiral sparks: tangential impulse creates a corkscrew flight
                double tangent = speed * 0.72;
                vx += -Math.sin(angle) * tangent;
                vz += Math.cos(angle) * tangent;
            }
            VX[k] = vx;
            VY[k] = (0.8 + Math.random() * 2.0) * (crit ? 1.8 : weak ? 0.6 : 1);
            VZ[k] = vz;
            double baseSize = (type == SPARK ? 0.036 : type == DOT ? 0.025 : 0.06 + Math.random() * 0.03);
            if (!weak && (style == 6 || style == 7)) baseSize *= 1.25;
            SIZE[k] = baseSize * (crit ? 1.35 : weak ? 0.5 : 1);
            SPIN[k] = Math.random() * Math.PI * 2;
            TYPE[k] = type;
            KIND[k] = kind;
            BORN[k] = now;
            LIFE_OF[k] = weak ? WEAK_LIFE : crit ? CRIT_LIFE : LIFE;
            CELL[k] = Long.MIN_VALUE;
        }
        aliveUntil = Math.max(aliveUntil, now + CRIT_LIFE);
    }

    /** Несколько звёздочек вокруг цели: разлетаются в стороны, чтобы не закрывать прицел. */
    public static void glints(Entity target, int kind) {
        boolean crit = kind == CRIT;
        if (!stars || kind == WEAK) {
            return;
        }
        Vec3d center = target.getBoundingBox().getCenter();
        long now = System.currentTimeMillis();
        int count = crit ? 9 : 4;
        if (Polish.lite()) {
            count = crit ? 5 : 2;
        }
        double turn = Math.random() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double angle = turn + Math.PI * 2 * i / count + (Math.random() - 0.5) * 0.5;
            double speed = (2.0 + Math.random() * 1.4) * (crit ? 1.2 : 1);
            int k = next;
            next = (next + 1) % LIMIT;
            X[k] = center.x + Math.cos(angle) * 0.25;
            Y[k] = center.y + (Math.random() - 0.5) * 0.6;
            Z[k] = center.z + Math.sin(angle) * 0.25;
            VX[k] = Math.cos(angle) * speed;
            VY[k] = 0.4 + Math.random() * 1.4;
            VZ[k] = Math.sin(angle) * speed;
            SIZE[k] = (0.08 + Math.random() * 0.05) * (crit ? 1.25 : 1);
            SPIN[k] = Math.random() * Math.PI * 2;
            TYPE[k] = GLINT;
            KIND[k] = kind;
            BORN[k] = now;
            LIFE_OF[k] = GLINT_LIFE;
            CELL[k] = Long.MIN_VALUE;
        }
        aliveUntil = Math.max(aliveUntil, now + GLINT_LIFE);
    }

    public static void clear() {
        java.util.Arrays.fill(BORN, 0L);
        java.util.Arrays.fill(RBORN, 0L);
        aliveUntil = 0;
    }

    public static void render() {
        long now = System.currentTimeMillis();
        long nano = System.nanoTime();
        double dt = Math.min(0.05, (nano - lastFrame) / 1_000_000_000.0);
        lastFrame = nano;
        if (now > aliveUntil) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        var camera = client.gameRenderer.getCamera();
        Vec3d eye = ((CameraAccessor) camera).armorhud$pos();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        fwdX = (float) (-Math.sin(yaw) * Math.cos(pitch));
        fwdY = (float) -Math.sin(pitch);
        fwdZ = (float) (Math.cos(yaw) * Math.cos(pitch));
        rightX = (float) -Math.cos(yaw);
        rightZ = (float) -Math.sin(yaw);
        // up = right x forward
        upX = -rightZ * fwdY;
        upY = rightZ * fwdX - rightX * fwdZ;
        upZ = rightX * fwdY;
        if (shapeLayer == null) {
            shapeLayer = RenderLayers.energySwirl(Identifier.of("armorhud", "textures/fx/white.png"), 0f, 0f);
            haloLayer = RenderLayers.energySwirl(Identifier.of("armorhud", "textures/fx/glow.png"), 0f, 0f);
        }
        for (int i = 0; i < LIMIT; i++) {
            if (now - BORN[i] <= LIFE_OF[i]) {
                step(i, dt, client);
            }
        }
        int rgb = HitParticles.color();
        int light = HitParticles.light();

        // Ореолы и вспышки — один слой, поэтому и один вызов отрисовки.
        BufferBuilder halo = begin();
        if (Glow.on()) {
            for (int i = 0; i < LIMIT; i++) {
                long age = now - BORN[i];
                if (age > LIFE_OF[i]) {
                    continue;
                }
                double a = age / (double) LIFE_OF[i];
                float x = (float) (X[i] - eye.x), y = (float) (Y[i] - eye.y), z = (float) (Z[i] - eye.z);
                if (x * fwdX + y * fwdY + z * fwdZ < -0.5f) {
                    continue;
                }
                sprite(halo, x, y, z, (float) (SIZE[i] * (TYPE[i] == GLINT ? 2 : 3)),
                    argb((KIND[i] == WEAK ? 25 : 80) * (1 - a * a), KIND[i] == CRIT ? critColor() : rgb));
            }
        }
        flashes(halo, now, eye);
        var glows = halo.endNullable();
        if (glows != null) {
            EffectBloom.draw(haloLayer, glows);
        }

        BufferBuilder b = Fx.begin();
        for (int r = 0; r < RINGS; r++) {
            long age = now - RBORN[r];
            if (age > RING_LIFE) {
                continue;
            }
            double k = age / (double) RING_LIFE;
            double radius = 0.1 + (RCRIT[r] ? 0.9 : 0.45) * (1 - Math.pow(1 - k, 3));
            float x = (float) (RX[r] - eye.x), y = (float) (RY[r] - eye.y), z = (float) (RZ[r] - eye.z);
            int color = argb(150 * (1 - k), RCRIT[r] ? critColor() : light);
            float outer = (float) radius, inner = (float) (radius - 0.03 * (1 - k));
            for (int i = 0; i < 24; i++) {
                double a0 = i * Math.PI / 12, a1 = (i + 1) * Math.PI / 12;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                point(b, x, y, z, c0 * outer, s0 * outer, color);
                point(b, x, y, z, c1 * outer, s1 * outer, color);
                point(b, x, y, z, c1 * inner, s1 * inner, color);
                point(b, x, y, z, c0 * inner, s0 * inner, color);
            }
        }
        for (int i = 0; i < LIMIT; i++) {
            long ageMs = now - BORN[i];
            if (ageMs > LIFE_OF[i] || TYPE[i] == STAR || TYPE[i] == GLINT) {
                continue; // звёздочки рисуются отдельным слоем с текстурой
            }
            double age = ageMs / (double) LIFE_OF[i];
            double fade = (1 - age * age) * (KIND[i] == WEAK ? 0.45 : 1);
            int tint = KIND[i] == CRIT ? critColor() : i % 2 == 0 ? rgb : light;
            double s = SIZE[i] * Math.min(1, age * 8) * (1 - 0.45 * age);
            if (TYPE[i] == SHARD) {
                shard(b, i, s * 1.5, SPIN[i] + age * 9, tint, fade);
            } else {
                // Хвост вытянут против скорости и гаснет к концу.
                double tail = TYPE[i] == SPARK ? 0.09 : TYPE[i] == ORB ? 0.13 : 0.03;
                double w = TYPE[i] == ORB ? s * 0.8 : s * 0.7;
                Fx.seg(b, X[i], Y[i], Z[i], X[i] - VX[i] * tail, Y[i] - VY[i] * tail, Z[i] - VZ[i] * tail,
                    w, 0, tint, tint, fade, 0);
            }
        }
        Fx.end(b, shapeLayer);

        // Сферы и точки: мягкий ореол и белое ядро.
        BufferBuilder orbs = Fx.begin();
        for (int i = 0; i < LIMIT; i++) {
            long ageMs = now - BORN[i];
            if (ageMs > LIFE_OF[i] || TYPE[i] != ORB && TYPE[i] != DOT && TYPE[i] != SPARK) {
                continue;
            }
            double age = ageMs / (double) LIFE_OF[i];
            double fade = (1 - age * age) * (KIND[i] == WEAK ? 0.45 : 1);
            int tint = KIND[i] == CRIT ? critColor() : i % 2 == 0 ? rgb : light;
            double s = SIZE[i] * (1 - 0.4 * age) * (TYPE[i] == SPARK ? 1.4 : 2.4);
            Fx.sprite(orbs, X[i], Y[i], Z[i], s, 0, tint, fade);
            Fx.sprite(orbs, X[i], Y[i], Z[i], s * 0.4, 0, 0xFFFFFF, fade * 0.8);
        }
        Fx.end(orbs, Fx.soft());
        renderStars(now, eye, rgb, light);
    }

    /** Кристалл: вытянутый октаэдр, вращается в трёх измерениях; грани разной яркости. */
    private static void shard(BufferBuilder b, int i, double s, double spin, int rgb, double fade) {
        double tilt = SPIN[i] * 0.7 + spin * 0.4;
        double ax = Math.sin(tilt) * Math.cos(SPIN[i]), ay = Math.cos(tilt), az = Math.sin(tilt) * Math.sin(SPIN[i]);
        double ux = -Math.sin(SPIN[i]), uz = Math.cos(SPIN[i]);
        double vx = ay * uz, vy = az * ux - ax * uz, vz = -ay * ux;
        for (int f = 0; f < 4; f++) {
            double a0 = spin + f * Math.PI / 2, a1 = a0 + Math.PI / 2, w = s * 0.45;
            double x0 = X[i] + (ux * Math.cos(a0) + vx * Math.sin(a0)) * w;
            double y0 = Y[i] + vy * Math.sin(a0) * w;
            double z0 = Z[i] + (uz * Math.cos(a0) + vz * Math.sin(a0)) * w;
            double x1 = X[i] + (ux * Math.cos(a1) + vx * Math.sin(a1)) * w;
            double y1 = Y[i] + vy * Math.sin(a1) * w;
            double z1 = Z[i] + (uz * Math.cos(a1) + vz * Math.sin(a1)) * w;
            double shade = fade * (0.3 + 0.18 * f);
            for (int end = -1; end <= 1; end += 2) {
                double len = s * 1.3 * end;
                Fx.p(b, X[i] + ax * len, Y[i] + ay * len, Z[i] + az * len, 0xFFFFFF, fade);
                Fx.p(b, x0, y0, z0, rgb, shade);
                Fx.p(b, x1, y1, z1, rgb, shade);
                Fx.p(b, x1, y1, z1, rgb, shade);
            }
        }
    }

    /** Крупная вспышка в точке крита: цветной ореол и белое ядро. */
    private static void flashes(BufferBuilder b, long now, Vec3d eye) {
        for (int r = 0; r < RINGS; r++) {
            long age = now - RBORN[r];
            if (!RCRIT[r] && style != 4 || age > RING_LIFE) {
                continue;
            }
            double k = age / (double) RING_LIFE;
            float size = (float) (0.35 + 0.75 * (1 - Math.pow(1 - k, 3)));
            double fade = (1 - k) * (1 - k);
            float x = (float) (RX[r] - eye.x), y = (float) (RY[r] - eye.y), z = (float) (RZ[r] - eye.z);
            sprite(b, x, y, z, size, argb(220 * fade, RCRIT[r] ? critColor() : HitParticles.color()));
            sprite(b, x, y, z, size * 0.35f, argb(200 * fade, 0xFFFFFF));
        }
    }

    private static void renderStars(long now, Vec3d eye, int rgb, int light) {
        if (starLayer == null) {
            starLayer = RenderLayers.energySwirl(ProceduralTextures.starLight(), 0f, 0f);
        }
        BufferBuilder b = begin();
        for (int i = 0; i < LIMIT; i++) {
            long ageMs = now - BORN[i];
            if (ageMs > LIFE_OF[i] || TYPE[i] != STAR && TYPE[i] != GLINT) {
                continue;
            }
            float x = (float) (X[i] - eye.x), y = (float) (Y[i] - eye.y), z = (float) (Z[i] - eye.z);
            float depth = x * fwdX + y * fwdY + z * fwdZ;
            if (depth < 0.2f) {
                continue;
            }
            double age = ageMs / (double) LIFE_OF[i];
            // Вблизи камеры гаснут, чтобы не мешать в бою.
            double near = Math.min(1.0, Math.max(0.0, (depth - 0.4) / 1.4));
            double fade = (1 - age * age) * near;
            double grow = Math.min(1, age * 10) * (1 - 0.4 * age);
            float s = (float) (SIZE[i] * (TYPE[i] == STAR ? 2.2 : 1.0) * grow);
            double spin = SPIN[i] + age * 4.5;
            glint(b, x, y, z, s, spin, argb(255 * fade, KIND[i] == CRIT ? critColor() : i % 2 == 0 ? light : rgb));
            glint(b, x, y, z, s * 0.45f, spin, argb(140 * fade, 0xFFFFFF)); // белое ядро
        }
        var built = b.endNullable();
        if (built != null) {
            EffectBloom.draw(starLayer, built);
        }
    }

    private static void glint(BufferBuilder b, float x, float y, float z, float s, double spin, int argb) {
        float c = (float) Math.cos(spin) * s, n = (float) Math.sin(spin) * s;
        corner(b, x, y, z, -c + n, -n - c, 0, 1, argb);
        corner(b, x, y, z, c + n, n - c, 1, 1, argb);
        corner(b, x, y, z, c - n, n + c, 1, 0, argb);
        corner(b, x, y, z, -c - n, -n + c, 0, 0, argb);
    }

    /** Скорость, гравитация и отскок от верхней грани блока. */
    private static void step(int i, double dt, MinecraftClient client) {
        double drag = Math.max(0, 1 - (KIND[i] == CRIT && TYPE[i] != GLINT ? CRIT_DRAG : DRAG) * dt);
        VX[i] *= drag;
        VY[i] = VY[i] * drag - GRAVITY * (TYPE[i] == GLINT ? 0.3 : TYPE[i] == ORB ? 0.35 : KIND[i] == CRIT ? 0.55 : 1.0) * dt;
        VZ[i] *= drag;
        double nx = X[i] + VX[i] * dt, ny = Y[i] + VY[i] * dt, nz = Z[i] + VZ[i] * dt;
        if (client.world != null && VY[i] < 0) {
            BLOCK.set(nx, ny, nz);
            long cell = BLOCK.asLong();
            if (cell != CELL[i]) {
                CELL[i] = cell;
                VoxelShape shape = client.world.getBlockState(BLOCK).getCollisionShape(client.world, BLOCK);
                CELL_TOP[i] = shape.isEmpty() ? Double.NaN : BLOCK.getY() + shape.getMax(Direction.Axis.Y);
            }
            double top = CELL_TOP[i];
            if (!Double.isNaN(top)) {
                if (ny <= top && Y[i] >= top - 0.05) {
                    ny = top + 0.002;
                    VX[i] *= 0.7;
                    VZ[i] *= 0.7;
                    VY[i] = -VY[i] * RESTITUTION;
                    if (Math.abs(VY[i]) < 0.4) {
                        VY[i] = 0;
                    }
                }
            }
        }
        X[i] = nx;
        Y[i] = ny;
        Z[i] = nz;
    }

    private static void sprite(BufferBuilder b, float x, float y, float z, float s, int argb) {
        corner(b, x, y, z, -s, -s, 0, 1, argb);
        corner(b, x, y, z, s, -s, 1, 1, argb);
        corner(b, x, y, z, s, s, 1, 0, argb);
        corner(b, x, y, z, -s, s, 0, 0, argb);
    }

    private static void corner(BufferBuilder b, float x, float y, float z, float right, float up,
            float u, float v, int argb) {
        put(b, x + rightX * right + upX * up, y + upY * up, z + rightZ * right + upZ * up, u, v, argb);
    }

    private static void point(BufferBuilder b, float x, float y, float z, float right, float up, int argb) {
        corner(b, x, y, z, right, up, 0.5f, 0.5f, argb);
    }

    private static void vertex(BufferBuilder b, float x, float y, float z, int argb) {
        put(b, x, y, z, 0.5f, 0.5f, argb);
    }

    /** Слой складывает свет, поэтому прозрачность переводится в яркость цвета. */
    private static void put(BufferBuilder b, float x, float y, float z, float u, float v, int argb) {
        float k = (argb >>> 24) / 255f;
        b.vertex(x, y, z)
            .color((int) ((argb >> 16 & 255) * k), (int) ((argb >> 8 & 255) * k), (int) ((argb & 255) * k), 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }

    private static BufferBuilder begin() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
    }

    private static int argb(double alpha, int rgb) {
        return (int) Math.max(0, Math.min(255, alpha)) << 24 | rgb;
    }
}
