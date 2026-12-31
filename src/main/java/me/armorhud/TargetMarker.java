package me.armorhud;

import me.armorhud.render.CircleLut;
import me.armorhud.render.ProceduralTextures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/**
 * TargetESP: четыре неоновые угловые скобки вокруг торса цели.
 * Цель захватывается автоматически — ближайший видимый игрок в радиусе действия,
 * приоритет у того, кто под прицелом. Скобки считаются в мировых координатах
 * интерполированной позиции и проецируются на экран: рисуются 2D-линиями в HUD,
 * поэтому не зависят от мировых слоёв рендера и модов на рендер.
 */
public class TargetMarker {
    public static final String[] COLOR_NAMES = {"Accent", "Custom", "Gradient", "Palette"};

    public static boolean enabled = true;
    public static final String[] STYLES = {"Ghosts", "Jello", "Marker", "Soul", "Brackets", "Spin", "Rings", "Spiral", "Crystals", "Scanner", "Orbit"};
    public static int style = 0;
    public static int colorMode = 3;
    public static int hue = 300;      // градусы для Custom
    public static int thickness = 2;  // 1..5
    public static int size = 100;     // %
    public static int range = 28;     // блоков
    public static boolean mobs = true; // отмечать не только игроков

    private static final long APPEAR = 260;   // появление, мс
    private static final long HOLD = 240;     // удержание после потери видимости, мс
    private static final long LOS_CHECK = 120; // как часто перепроверять стену, мс

    private static LivingEntity target;
    private static long pickAt;
    private static long appearedAt;
    private static long lastSeen;
    private static long losAt;
    private static boolean visible;
    private static double time;
    private static long lastFrame = System.nanoTime();

    /** Захваченная цель или null: нужна TargetHUD. */
    static LivingEntity locked() {
        return enabled && target instanceof PlayerEntity && !target.isRemoved() ? target : null;
    }

    private static boolean failed;
    private static DrawContext canvas;
    private static Vec3d eye, right, up, forward;
    private static double focal, centerX, centerY, stretchX, stretchY;

    public static void hud(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        try {
            canvas = context;
            render(client, counter.getTickProgress(false));
        } catch (RuntimeException e) {
            if (!failed) {
                failed = true; // в лог пишем один раз
                e.printStackTrace();
            }
        }
    }

    private static void render(MinecraftClient client, float delta) {
        if (!enabled || client.player == null || client.world == null) {
            target = null;
            return;
        }
        long now = System.currentTimeMillis();
        long nano = System.nanoTime();
        time += Math.min(0.1, (nano - lastFrame) / 1_000_000_000.0);
        lastFrame = nano;

        if (target == null || target.isRemoved()) {
            return;
        }

        // Захват: рамка плавно сходится к цели и проявляется. Потеря: быстро гаснет.
        double appear = Math.min(1.0, (now - appearedAt) / (double) APPEAR);
        double eased = 1 - Math.pow(1 - appear, 3);
        // Пока цель видна, рамка не мигает между тиками; гаснет только после потери.
        float alpha = (float) (eased * (visible ? 1.0 : Math.max(0.0, 1 - (now - lastSeen) / (double) HOLD)));
        if (alpha <= 0.01f) {
            return;
        }
        double scale = (1.3 - 0.3 * eased) * size / 100.0;
        double pulse = 1 + 0.035 * Math.sin(time * 4.2);

        Vec3d feet = target.getLerpedPos(delta);
        double height = target.getHeight();
        Vec3d center = feet.add(0, height * 0.48, 0);
        double halfW = Math.max(0.42, target.getWidth() * 0.9) * scale * pulse;
        double halfH = height * 0.42 * scale * pulse;

        var camera = client.gameRenderer.getCamera();
        double yaw = Math.toRadians(camera.getYaw()), pitch = Math.toRadians(camera.getPitch());
        right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        up = new Vec3d(-Math.sin(yaw) * Math.sin(pitch), Math.cos(pitch), Math.cos(yaw) * Math.sin(pitch));
        forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        eye = ((me.armorhud.mixin.CameraAccessor) camera).armorhud$pos();
        centerX = canvas.getScaledWindowWidth() / 2.0;
        centerY = canvas.getScaledWindowHeight() / 2.0;
        focal = centerY / Math.tan(Math.toRadians(Reflections.fov) / 2);
        stretchX = Polish.stretchX / 100.0;
        stretchY = Polish.stretchY / 100.0;

        if (style < 4) {
            return; // новые режимы рисуются в мире, см. world()
        }
        float width = 0.8f + thickness * 0.6f;
        double k = scale * pulse;
        aura(feet, center, k, alpha);
        switch (style - 4) {
            case 1 -> frame(client, center, right, up, k, time * 1.8, alpha);
            case 2 -> {
                for (int i = 0; i < 3; i++) {
                    double y = height * (0.2 + 0.3 * i) + 0.08 * Math.sin(time * 3 + i * 2);
                    circle(feet.add(0, y, 0), 0.65 * k, time * (i % 2 == 0 ? 1.5 : -1.5), 1.6 * Math.PI, alpha, width);
                }
            }
            case 3 -> {
                for (int arm = 0; arm < 2; arm++) {
                    Vec3d last = null;
                    for (int i = 0; i <= 30; i++) {
                        double t = i / 30.0, ang = time * 2.5 + t * Math.PI * 3 + arm * Math.PI;
                        Vec3d p = feet.add(Math.cos(ang) * 0.65 * k, t * height, Math.sin(ang) * 0.65 * k);
                        if (last != null) {
                            line(last, p, color(arm * 2 - 1, i > 15 ? 1 : -1), (float) (alpha * Math.sin(Math.PI * t)), width);
                        }
                        last = p;
                    }
                }
            }
            case 4 -> {
                for (int i = 0; i < 6; i++) {
                    double ang = time * 1.4 + i * Math.PI / 3;
                    Vec3d p = center.add(Math.cos(ang) * 0.75 * k, 0.3 * Math.sin(time * 2 + i * 1.7), Math.sin(ang) * 0.75 * k);
                    Vec3d t = p.add(0, 0.16, 0), d = p.add(0, -0.16, 0);
                    Vec3d l = p.add(right.multiply(-0.07)), r = p.add(right.multiply(0.07));
                    int rgb = color(i % 2 * 2 - 1, i % 3 - 1);
                    line(t, l, rgb, alpha, width * 0.7f);
                    line(l, d, rgb, alpha, width * 0.7f);
                    line(d, r, rgb, alpha, width * 0.7f);
                    line(r, t, rgb, alpha, width * 0.7f);
                }
            }
            case 5 -> {
                double wave = Math.sin(time * 2.2);
                double y = height * (0.5 + 0.5 * wave);
                double trail = Math.cos(time * 2.2) >= 0 ? -0.09 : 0.09;
                for (int i = 0; i < 4; i++) {
                    double at = Math.max(0, Math.min(height, y + trail * i));
                    circle(feet.add(0, at, 0), 0.65 * k, 0, 2 * Math.PI, alpha * (1 - i * 0.24f), width);
                }
            }
            case 6 -> {
                for (int ring = 0; ring < 3; ring++) {
                    double spin = time * (1.3 + ring * 0.4) + ring * 2.1;
                    Vec3d last = null;
                    for (int i = 0; i <= 14; i++) {
                        double ang = spin + i * 0.16;
                        Vec3d p = center.add(Math.cos(ang) * 0.75 * k,
                            Math.sin(ang + ring * 2.1) * 0.55 * k, Math.sin(ang) * 0.75 * k);
                        if (last != null) {
                            line(last, p, color(ring - 1, 1), alpha * i / 14f, width);
                        }
                        last = p;
                    }
                }
            }
            default -> frame(client, center, right, up, k, 0, alpha);
        }
    }

    /** Режимы 0..3: аддитивная геометрия в мире с проверкой глубины. */
    static void world(MinecraftClient client, float delta) {
        LivingEntity t = target;
        if (!enabled || style > 3 || t == null || t.isRemoved()) {
            return;
        }
        long now = System.currentTimeMillis();
        double appear = Math.min(1.0, (now - appearedAt) / (double) APPEAR);
        double eased = 1 - Math.pow(1 - appear, 3);
        double alpha = eased * (visible ? 1.0 : Math.max(0.0, 1 - (now - lastSeen) / (double) HOLD));
        if (alpha <= 0.01) {
            return;
        }
        double clock = (now % 1_000_000) / 1000.0;
        time = clock; // нужен для color()
        double hurt = Math.max(0, t.hurtTime - delta) / 10.0;
        double k = (1.3 - 0.3 * eased) * size / 100.0;
        Vec3d feet = t.getLerpedPos(delta);
        double h = t.getHeight();
        double radius = Math.max(0.55, t.getWidth() * 1.1) * k;
        double wide = 0.04 + thickness * 0.015;
        int a = color(1, 1), c = color(-1, -1);
        double x = feet.x, y = feet.y, z = feet.z;

        if (style == 0) { // Ghosts
            var b = Fx.begin();
            int samples = Polish.lite() ? 18 : 34;
            double third = Math.PI * 2 / 3;
            for (int g = 0; g < 3; g++) {
                int rgb = g == 1 ? c : a;
                // Хвост — это прошлые положения того же орба: размер плавно убывает к кончику.
                for (int j = samples; j >= 0; j--) {
                    double age = j / (double) samples;
                    double at = clock - age * 0.45;
                    double ang = at * 3.2 + g * third;
                    double left = 1 - age;
                    double nx = x + Math.cos(ang) * radius;
                    double ny = y + h * (0.5 + 0.45 * Math.sin(at * 2.3 + g * third));
                    double nz = z + Math.sin(ang) * radius;
                    Fx.sprite(b, nx, ny, nz, (0.025 + 0.17 * left) * k, 0, rgb, alpha * 0.6 * left * Math.sqrt(left));
                    if (j == 0) {
                        Fx.sprite(b, nx, ny, nz, 0.42 * k, 0, rgb, alpha * 0.3);
                        Fx.sprite(b, nx, ny, nz, 0.2 * k, 0, rgb, alpha);
                        Fx.sprite(b, nx, ny, nz, 0.08 * k, 0, 0xFFFFFF, alpha);
                    }
                }
            }
            Fx.end(b, Fx.soft());
            return;
        }
        var b = Fx.begin();
        if (style == 1) { // Jello
            double phase = clock * 2.6;
            double ry = h * (0.5 - 0.5 * Math.cos(phase));
            double tail = -Math.sin(phase) * h * 0.32; // шлейф позади движения
            // Объёмный свет сканера: длинный шлейф за кольцом, ореол вверх и вниз, тонкая плоскость луча.
            Fx.band(b, x, y + ry, z, radius, 0, alpha * 0.6, radius, tail, 0, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius * 0.985, 0, alpha * 0.3, radius * 0.985, tail * 1.4, 0, 0, Math.PI * 2, 48, c, a, -clock);
            Fx.band(b, x, y + ry, z, radius, 0, alpha * 0.3, radius, h * 0.14, 0, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius, 0, alpha * 0.3, radius, -h * 0.14, 0, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius * 0.45, 0, 0, radius, 0, alpha * 0.14, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius, -wide, 0, radius, 0, alpha, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius, 0, alpha, radius, wide, 0, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius - wide * 2, 0, 0, radius, 0, alpha * 0.6, 0, Math.PI * 2, 48, a, c, clock * 2);
            Fx.band(b, x, y + ry, z, radius, 0, alpha * 0.6, radius + wide * 2, 0, 0, 0, Math.PI * 2, 48, a, c, clock * 2);
        } else {
            // Центр сдвинут к камере, чтобы фигура не тонула в модели.
            double cx = x, cy = y + h * 0.52, cz = z;
            double ex = Glow.eyeX() - cx, ey = Glow.eyeY() - cy, ez = Glow.eyeZ() - cz;
            double dist = Math.max(0.01, Math.sqrt(ex * ex + ey * ey + ez * ez));
            double shift = Math.min(0.6, dist * 0.4);
            double fit = k * (dist - shift) / dist;
            cx += ex / dist * shift;
            cy += ey / dist * shift;
            cz += ez / dist * shift;
            if (style == 2) { // Marker: ромб из угловых скобок, сужается при ударе
                double r = h * 0.4 * fit * (1 - 0.3 * hurt);
                double roll = clock * 1.3;
                for (int i = 0; i < 4; i++) {
                    double at = roll + i * Math.PI / 2;
                    double px = Math.cos(at) * r, py = Math.sin(at) * r;
                    for (int side = -1; side <= 1; side += 2) {
                        double qx = px + (Math.cos(at + side * Math.PI / 2) * r - px) * 0.38;
                        double qy = py + (Math.sin(at + side * Math.PI / 2) * r - py) * 0.38;
                        double len = Math.max(1.0e-4, Math.hypot(qx - px, qy - py));
                        double ox = -(qy - py) / len * wide, oy = (qx - px) / len * wide;
                        for (int s = -1; s <= 1; s += 2) {
                            Fx.flat(b, cx, cy, cz, px, py, a, alpha);
                            Fx.flat(b, cx, cy, cz, px + ox * s, py + oy * s, a, 0);
                            Fx.flat(b, cx, cy, cz, qx + ox * s, qy + oy * s, c, 0);
                            Fx.flat(b, cx, cy, cz, qx, qy, c, alpha);
                        }
                    }
                }
            } else { // Soul: пульсирующий контур и орбитальная дуга
                double r = h * 0.48 * fit * (1 + 0.06 * Math.sin(clock * 4));
                for (int i = 0; i < 48; i++) {
                    double a0 = i * Math.PI / 24, a1 = (i + 1) * Math.PI / 24;
                    for (int side = -1; side <= 1; side += 2) {
                        double edge = r + side * wide * 2;
                        Fx.flat(b, cx, cy, cz, Math.cos(a0) * r, Math.sin(a0) * r, a, alpha * 0.75);
                        Fx.flat(b, cx, cy, cz, Math.cos(a0) * edge, Math.sin(a0) * edge, a, 0);
                        Fx.flat(b, cx, cy, cz, Math.cos(a1) * edge, Math.sin(a1) * edge, a, 0);
                        Fx.flat(b, cx, cy, cz, Math.cos(a1) * r, Math.sin(a1) * r, a, alpha * 0.75);
                    }
                }
                double px = 0, py = 0, pz = 0;
                for (int i = 0; i <= 28; i++) {
                    double ang = clock * 3 - i * 0.12;
                    double nx = x + Math.cos(ang) * radius;
                    double ny = y + h * 0.5 + Math.sin(ang) * h * 0.25;
                    double nz = z + Math.sin(ang) * radius;
                    if (i > 0) {
                        double k0 = 1 - (i - 1) / 28.0, k1 = 1 - i / 28.0;
                        Fx.seg(b, px, py, pz, nx, ny, nz, wide * 1.6 * k0, wide * 1.6 * k1, c, c,
                            alpha * k0, alpha * k1);
                    }
                    px = nx;
                    py = ny;
                    pz = nz;
                }
            }
        }
        Fx.end(b, Fx.solid());
    }

    /** Свечение за целью, пульсирующее кольцо у ног и три искры, бегущие по нему. */
    private static void aura(Vec3d feet, Vec3d center, double k, float alpha) {
        int rgb = color(1, 1);
        sprite(ProceduralTextures.softGlow(), center, 0.9 * k, 0.9 * k, (int) (55 * alpha) << 24 | rgb);
        double radius = 0.75 * k * (1 + 0.08 * Math.sin(time * 4));
        // Чем круче смотрим вниз, тем круглее кольцо.
        double flat = Math.max(0.18, Math.min(1, Math.abs(eye.y - feet.y) / Math.max(0.1, eye.distanceTo(feet))));
        // 0.72 — радиус самого кольца внутри текстуры.
        sprite(ProceduralTextures.ringGlow(), feet.add(0, 0.05, 0), radius / 0.72, radius * flat / 0.72,
            (int) (220 * alpha) << 24 | rgb);
        for (int i = 0; i < 3; i++) {
            double angle = time * 2.4 + i * Math.PI * 2 / 3;
            sprite(ProceduralTextures.starSpark(), feet.add(Math.cos(angle) * radius, 0.05, Math.sin(angle) * radius),
                0.16, 0.16, (int) (255 * alpha) << 24 | rgb);
        }
    }

    /** Текстура лицом к экрану в точке мира; половины сторон заданы в блоках. */
    private static void sprite(Identifier texture, Vec3d at, double halfW, double halfH, int argb) {
        Vec3d p = at.subtract(eye);
        double z = p.dotProduct(forward);
        if (z < 0.3 || (argb >>> 24) < 4) {
            return;
        }
        double x = centerX + p.dotProduct(right) / z * focal * stretchX;
        double y = centerY - p.dotProduct(up) / z * focal * stretchY;
        double w = halfW / z * focal * stretchX, h = halfH / z * focal * stretchY;
        canvas.getMatrices().pushMatrix();
        canvas.getMatrices().translate((float) (x - w), (float) (y - h));
        canvas.getMatrices().scale((float) (w / 64), (float) (h / 64));
        canvas.drawTexture(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0f, 0f, 128, 128, 128, 128, 128, 128, argb);
        canvas.getMatrices().popMatrix();
    }

    /** Четыре уголка, выдвинутые перед моделью. */
    private static void frame(MinecraftClient client, Vec3d center, Vec3d right, Vec3d up, double k,
            double roll, float alpha) {
        Vec3d toEye = eye.subtract(center);
        double dist = Math.max(0.01, toEye.length());
        double shift = Math.min(0.55, dist * 0.4);
        Vec3d mid = center.add(toEye.multiply(shift / dist));
        double fit = k * (dist - shift) / dist;
        Vec3d x = right.multiply(Math.cos(roll)).add(up.multiply(Math.sin(roll))).multiply(0.55 * fit);
        Vec3d y = up.multiply(Math.cos(roll)).subtract(right.multiply(Math.sin(roll))).multiply(0.47 * fit);
        float width = 0.8f + thickness * 0.6f;
        int rgb = color(1, 1);
        for (int i = 0; i < 4; i++) {
            double sx = i % 2 == 0 ? 1 : -1, sy = i < 2 ? 1 : -1;
            Vec3d corner = mid.add(x.multiply(sx)).add(y.multiply(sy));
            line(corner, corner.subtract(x.multiply(sx * 0.45)), rgb, alpha, width);
            line(corner, corner.subtract(y.multiply(sy * 0.45)), rgb, alpha, width);
        }
    }

    private static void circle(Vec3d c, double radius, double from, double length, float alpha, float width) {
        Vec3d last = c.add(Math.cos(from) * radius, 0, Math.sin(from) * radius);
        double baseCos = Math.cos(from), baseSin = Math.sin(from);
        for (int i = 1; i <= 32; i++) {
            // Поворот таблицы на from без вызова sin/cos для каждой точки.
            int n = (int) Math.round(length / (Math.PI * 2) * CircleLut.SIZE * i / 32);
            double cos = CircleLut.COS[n], sin = CircleLut.SIN[n];
            Vec3d p = c.add((cos * baseCos - sin * baseSin) * radius, 0, (sin * baseCos + cos * baseSin) * radius);
            line(last, p, color(i > 16 ? 1 : -1, 1), alpha, width);
            last = p;
        }
    }

    /** Линия из мира на экране: мягкий ореол и яркая сердцевина. */
    private static void line(Vec3d a, Vec3d b, int rgb, float alpha, float width) {
        double px = a.x - eye.x, py = a.y - eye.y, pz0 = a.z - eye.z;
        double qx = b.x - eye.x, qy = b.y - eye.y, qz0 = b.z - eye.z;
        double pz = px * forward.x + py * forward.y + pz0 * forward.z;
        double qz = qx * forward.x + qy * forward.y + qz0 * forward.z;
        if (pz < 0.1 || qz < 0.1) {
            return; // за камерой
        }
        float x1 = (float) (centerX + (px * right.x + py * right.y + pz0 * right.z) / pz * focal * stretchX);
        float y1 = (float) (centerY - (px * up.x + py * up.y + pz0 * up.z) / pz * focal * stretchY);
        float x2 = (float) (centerX + (qx * right.x + qy * right.y + qz0 * right.z) / qz * focal * stretchX);
        float y2 = (float) (centerY - (qx * up.x + qy * up.y + qz0 * up.z) / qz * focal * stretchY);
        stroke(x1, y1, x2, y2, width * 1.8f, (int) (60 * alpha) << 24 | rgb);
        stroke(x1, y1, x2, y2, width * 0.7f, (int) (235 * alpha) << 24 | rgb);
    }

    private static void stroke(float x1, float y1, float x2, float y2, float width, int argb) {
        float dx = x2 - x1, dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.05f || (argb >>> 24) < 4) {
            return;
        }
        canvas.getMatrices().pushMatrix();
        canvas.getMatrices().translate(x1, y1);
        canvas.getMatrices().rotate((float) Math.atan2(dy, dx));
        canvas.getMatrices().translate(0f, -width / 2f);
        canvas.getMatrices().scale(length / 16f, width / 16f);
        canvas.fill(0, 0, 16, 16, argb);
        canvas.getMatrices().popMatrix();
    }

    private static int color(int sx, int sy) {
        return switch (colorMode) {
            case 1 -> java.awt.Color.HSBtoRGB(hue / 360f, 0.85f, 1f) & 0xFFFFFF;
            case 2 -> java.awt.Color.HSBtoRGB(
                (float) (((time * 0.12 + (sx + sy * 2) * 0.06) % 1.0 + 1.0) % 1.0), 0.7f, 1f) & 0xFFFFFF;
            case 3 -> (sx > 0 || sy > 0 ? me.armorhud.core.ThemeEngine.primaryColor()
                : me.armorhud.core.ThemeEngine.secondaryColor()) & 0xFFFFFF;
            default -> Theme.rgb();
        };
    }

    /** Раз в тик: поиск цели, проверка стены и сброс. В кадре этого больше нет. */
    static void tick(MinecraftClient client) {
        if (!enabled || client.player == null || client.world == null) {
            target = null;
            if (client.world == null) {
                TargetCard.forgetTarget();
                Sight.clear();
            }
            return;
        }
        acquire(client, System.currentTimeMillis());
    }

    private static void acquire(MinecraftClient client, long now) {
        // Поиск цели с лучами дорогой: не каждый кадр, а раз в LOS_CHECK мс.
        boolean search = now - pickAt >= LOS_CHECK || target == null && now - pickAt >= 50;
        if (search) {
            pickAt = now;
        }
        LivingEntity candidate = search ? pick(client) : target;
        if (candidate != null) {
            if (candidate != target) {
                target = candidate;
                appearedAt = now;
                losAt = 0;
                visible = false;
            }
            if (now - losAt >= LOS_CHECK) {
                losAt = now;
                visible = Sight.canSee(client, candidate);
            }
            if (visible) {
                lastSeen = now;
            }
        }
        if (target == null || now - lastSeen > HOLD || target.isRemoved() || !target.isAlive()
                || target.isInvisible()
                || target.squaredDistanceTo(client.player) > (range + 4) * (range + 4)) {
            target = null;
        }
    }

    /** Цель под прицелом, иначе ближайшая видимая; текущая удерживается, пока другая не станет заметно ближе. */
    private static LivingEntity pick(MinecraftClient client) {
        if (client.targetedEntity instanceof LivingEntity aimed && valid(client, aimed)) {
            return aimed;
        }
        LivingEntity best = null;
        double bestDist = range * range;
        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living) || !valid(client, living)) {
                continue;
            }
            double dist = living.squaredDistanceTo(client.player);
            if (dist < bestDist && Sight.canSee(client, living)) {
                bestDist = dist;
                best = living;
            }
        }
        if (target != null && valid(client, target) && visible
                && (best == null || bestDist > target.squaredDistanceTo(client.player) * 0.7)) {
            return target;
        }
        return best;
    }

    private static boolean valid(MinecraftClient client, LivingEntity entity) {
        if (entity == client.player || entity instanceof ArmorStandEntity
                || !mobs && !(entity instanceof PlayerEntity)) {
            return false;
        }
        return entity.isAlive() && !entity.isInvisible() && !entity.isSpectator()
            && entity.squaredDistanceTo(client.player) <= range * range;
    }

    /** Мягкая светящаяся точка в мире: используется также звёздами, пылью и нимбом. */
    static void dot(Vec3d c, Vec3d right, Vec3d up, double r, int argb) {
        if ((argb >>> 24) < 4) {
            return;
        }
        if (Glow.add(c, r, argb)) {
            return;
        }
        DrawStyle style = DrawStyle.filled(CombatFocus.apply(argb));
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, b = a + Math.PI / 4, e = a + Math.PI / 2;
            GizmoDrawing.quad(c, spot(c, right, up, r, a), spot(c, right, up, r, b),
                spot(c, right, up, r, e), style);
        }
    }

    private static Vec3d spot(Vec3d c, Vec3d right, Vec3d up, double r, double angle) {
        return c.add(right.multiply(Math.cos(angle) * r)).add(up.multiply(Math.sin(angle) * r));
    }

    static void forgetTarget() {
        target = null;
    }
}
