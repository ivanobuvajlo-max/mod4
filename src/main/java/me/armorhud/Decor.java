package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.core.FrameContext;
import me.armorhud.core.ThemeEngine;
import me.armorhud.core.motion.SpringPetPhysics;
import me.armorhud.core.trail.SmoothRibbonTrail;
import me.armorhud.mixin.CameraAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Спутники и украшения: ставит фигуры из DecorShapes в мир. Две отрисовки на группу. */
public class Decor {
    public static final String[] COMPANIONS = {"Off", "Koi", "Lantern Jellyfish", "Sky Whale"};
    /** Материал спутников: металл/хром или стекло/перламутр. Блик и контур считаются на CPU по вершинам. */
    public static final String[] MATERIALS = {"Off", "Metal", "Glass"};
    private static final int JELLY = 2;
    private static final int WHALE = 3;
    /** Питомец за спиной от первого лица: cos угла больше этого порога не виден. */
    private static final double BEHIND_DOT = -0.35;

    public static int companion = 0;
    public static int size = 100; // %
    public static boolean firstPerson = true;
    public static boolean astrolabe = false;
    public static boolean crown = false;
    public static boolean themeColors = false;
    /** Сглаженная лента за хвостом кита или под колоколом медузы. */
    public static boolean trail = false;
    public static int trailLength = 900; // мс
    public static int trailWidth = 100;  // %
    /** 0 — выкл, 1 — металл, 2 — стекло. */
    public static int materialMode = 0;
    /** Сила контурного света, проценты 0..100. */
    public static int rimIntensity = 60;
    /** Показатель степени контура: больше — тоньше полоса света у края. */
    public static int matcapPower = 3;

    private static final Identifier WHITE = Identifier.of("armorhud", "textures/fx/white.png");
    private static final Identifier ORB = Identifier.of("armorhud", "textures/fx/glow.png");
    // Слои создаются один раз: раньше RenderLayers вызывались каждый кадр.
    private static final RenderLayer SOLID_LAYER = RenderLayers.entityTranslucentEmissive(WHITE);
    private static final RenderLayer GLOW_LAYER = RenderLayers.energySwirl(ORB, 0f, 0f);
    private static final DecorShapes SHAPES = new DecorShapes();
    private static final SmoothRibbonTrail RIBBON = new SmoothRibbonTrail(ORB);

    // Направление света в локальных координатах фигуры (нормируется ниже).
    private static final float LIGHT_X = 0.35f, LIGHT_Y = 0.85f, LIGHT_Z = 0.45f;
    private static final float LIGHT_LEN = (float) Math.sqrt(LIGHT_X * LIGHT_X + LIGHT_Y * LIGHT_Y + LIGHT_Z * LIGHT_Z);
    private static final float SHININESS_METAL = 48f;
    private static final float SHININESS_GLASS = 96f;

    private static double clock;
    private static long last = System.nanoTime();

    // Хвост в мире: считается в render(), рисуется в следующем END_MAIN.
    private static double tailX, tailY, tailZ;
    private static boolean tailValid;
    private static double tailWidthFactor = 1.0;
    private static boolean trailFailed;

    /** Включена ли хоть одна часть спутника. */
    public static boolean wanted() {
        return companion != 0 || astrolabe || crown;
    }

    static void render(MinecraftClient client) {
        tailValid = false;
        if (!wanted()) {
            return;
        }
        var player = client.player;
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - last) / 1_000_000_000.0);
        last = now;
        if (player == null || client.world == null || player.isInvisible() || player.isSpectator()
                || !SpringPetPhysics.active()) {
            return;
        }
        float delta = client.getRenderTickCounter().getTickProgress(false);
        // Ноги игрока в этом кадре: интерполяция без Vec3d.
        double feetX = MathHelper.lerp(delta, player.lastRenderX, player.getX());
        double feetY = MathHelper.lerp(delta, player.lastRenderY, player.getY());
        double feetZ = MathHelper.lerp(delta, player.lastRenderZ, player.getZ());
        clock = (clock + dt * (1 + Math.min(1.0, player.getVelocity().horizontalLength() * 4))) % 100_000;

        boolean inside = client.options.getPerspective().isFirstPerson();
        SHAPES.accent = themeColors ? HitParticles.color() & 0xFFFFFF : -1;
        SHAPES.gain = 0.85f + 0.2f * BloomFx.level();
        SHAPES.lite = Polish.lite();
        Vec3d eye = ((CameraAccessor) client.gameRenderer.getCamera()).armorhud$pos();
        float time = (float) clock;

        double ax = SpringPetPhysics.x(), ay = SpringPetPhysics.y(), az = SpringPetPhysics.z();
        if (companion != 0 && (firstPerson || !inside) && !behindCamera(client, eye, ax, ay, az, inside)) {
            double scale = size / 100.0;
            double yaw = SpringPetPhysics.yaw();
            double cos = Math.cos(yaw), sin = Math.sin(yaw);
            // Единичные оси фигуры: right = (cos, 0, −sin), back = (sin, 0, cos).
            double lx = eye.x - ax, ly = eye.y - ay, lz = eye.z - az;
            SHAPES.clear();
            SHAPES.eyeX = (float) ((lx * cos - lz * sin) / scale);
            SHAPES.eyeY = (float) (ly / scale);
            SHAPES.eyeZ = (float) ((lx * sin + lz * cos) / scale);
            switch (companion) {
                case 1 -> SHAPES.koi(time);
                case 2 -> SHAPES.jelly(time);
                default -> SHAPES.whale(time);
            }
            double rxS = cos * scale, rzS = -sin * scale;
            double bxS = sin * scale, bzS = cos * scale;
            draw(ax - eye.x, ay - eye.y, az - eye.z, rxS, rzS, bxS, bzS, (float) scale,
                (float) SpringPetPhysics.roll(), materialMode != 0);
            if (companion == WHALE || companion == JELLY) {
                tailX = ax + rxS * SHAPES.tailX + bxS * SHAPES.tailZ;
                tailY = ay + SHAPES.tailY * scale;
                tailZ = az + rzS * SHAPES.tailX + bzS * SHAPES.tailZ;
                tailWidthFactor = companion == JELLY ? 0.7 : 1.0;
                tailValid = true;
            }
        }
        // Украшения на теле не видны от первого лица; в полёте и плавании поза другая.
        if ((astrolabe || crown) && !inside && !player.isGliding() && !player.isSwimming()) {
            double yaw = Math.toRadians(MathHelper.lerpAngleDegrees(delta, player.lastBodyYaw, player.bodyYaw));
            double cos = Math.cos(yaw), sin = Math.sin(yaw);
            // right = (−cos, 0, −sin), back = (sin, 0, −cos)
            double rx = -cos, rz = -sin, bx = sin, bz = -cos;
            double tx = eye.x - feetX, ty = eye.y - feetY, tz = eye.z - feetZ;
            SHAPES.clear();
            SHAPES.eyeX = (float) (tx * rx + tz * rz);
            SHAPES.eyeY = (float) ty;
            SHAPES.eyeZ = (float) (tx * bx + tz * bz);
            float drop = player.isSneaking() ? 0.25f : 0f;
            if (astrolabe) {
                SHAPES.astrolabe(time, drop);
            }
            if (crown) {
                SHAPES.crown(time, drop);
            }
            draw(feetX - eye.x, feetY - eye.y, feetZ - eye.z, rx, rz, bx, bz, 1f, 0f, false);
        }
    }

    /**
     * От первого лица питомец строго за спиной не виден: скалярное произведение взгляда и направления
     * на питомца ниже порога. Тогда ни фигура, ни лента не рисуются.
     */
    private static boolean behindCamera(MinecraftClient client, Vec3d eye, double ax, double ay, double az,
            boolean inside) {
        if (!inside) {
            return false;
        }
        Camera camera = client.gameRenderer.getCamera();
        double pitch = Math.toRadians(camera.getPitch());
        double yaw = Math.toRadians(camera.getYaw());
        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);
        double dx = ax - eye.x, dy = ay - eye.y, dz = az - eye.z;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-6) {
            return false;
        }
        return (fx * dx + fy * dy + fz * dz) / len < BEHIND_DOT;
    }

    /**
     * Лента за хвостом. Вызывается из VisualCore в END_MAIN без запросов состояния OpenGL.
     * Хвост берётся из предыдущего кадра: отставание в один кадр на орбите кита не видно.
     */
    public static void drawTrail(MinecraftClient client) {
        if (!trailActive() || client.world == null) {
            RIBBON.clear();
            return;
        }
        try {
            float scale = size / 100f;
            double width = 0.12 * scale * trailWidth / 100.0 * tailWidthFactor;
            float gain = (0.85f + 0.2f * BloomFx.level()) * CombatFocus.alpha();
            Vec3d cam = FrameContext.cameraPos(); // одна выборка на кадр
            RIBBON.render(tailX, tailY, tailZ, System.currentTimeMillis(), trailLength, width, gain,
                FrameContext.timeSeconds(), cam.x, cam.y, cam.z);
        } catch (RuntimeException e) {
            trailFailed = true; // ошибка выключает ленту, но не спутника
            RIBBON.clear();
            e.printStackTrace();
        }
    }

    /** Есть ли что рисовать лентой в этом кадре. */
    public static boolean trailActive() {
        return trail && tailValid && !trailFailed;
    }

    /** Сброс при выходе из мира: лента не должна тянуться в следующий мир. */
    public static void resetTrail() {
        RIBBON.clear();
        tailValid = false;
    }

    private static void draw(double ox, double oy, double oz, double rx, double rz, double bx, double bz,
            float up, float lean, boolean shade) {
        if (SHAPES.solid.size > 0) {
            BufferBuilder b = fill(SHAPES.solid, ox, oy, oz, rx, rz, bx, bz, up, lean, shade);
            SOLID_LAYER.draw(b.end());
        }
        if (SHAPES.glow.size > 0) {
            BufferBuilder b = fill(SHAPES.glow, ox, oy, oz, rx, rz, bx, bz, up, lean, false);
            GLOW_LAYER.draw(b.end());
        }
    }

    /** lean — крен: верх фигуры смещается вбок на lean·высоту. shade — считать блик и контур по вершинам. */
    private static BufferBuilder fill(DecorMesh mesh, double ox, double oy, double oz, double rx, double rz,
            double bx, double bz, float up, float lean, boolean shade) {
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        float fox = (float) ox, foy = (float) oy, foz = (float) oz;
        float frx = (float) rx, frz = (float) rz, fbx = (float) bx, fbz = (float) bz;
        float focus = CombatFocus.alpha();
        boolean additive = mesh == SHAPES.glow; // аддитивному слою гасим цвет, обычному — альфу
        for (int i = 0; i < mesh.size; i += DecorMesh.STRIDE) {
            float x = mesh.data[i], y = mesh.data[i + 1], z = mesh.data[i + 2];
            float sx = x + lean * y;
            int c = Float.floatToRawIntBits(mesh.data[i + 5]);
            if (shade && materialMode != 0) {
                c = shadeVertex(c, x, y, z, mesh.data[i + 6], mesh.data[i + 7], mesh.data[i + 8]);
            }
            if (focus < 1f) {
                if (additive) {
                    c = c & 0xFF000000 | (int) ((c >> 16 & 255) * focus) << 16
                        | (int) ((c >> 8 & 255) * focus) << 8 | (int) ((c & 255) * focus);
                } else {
                    c = CombatFocus.fade(c, focus);
                }
            }
            b.vertex(fox + sx * frx + z * fbx, foy + y * up, foz + sx * frz + z * fbz)
                .color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24)
                .texture(mesh.data[i + 3], mesh.data[i + 4])
                .overlay(0, 10)
                .light(240, 240)
                .normal(0f, 1f, 0f);
        }
        return b;
    }

    /**
     * Блик и контур по вершине. Всё в локальных координатах фигуры: нормаль, взгляд и свет.
     * Металл: плотный блик с оттенком темы. Стекло: центр прозрачен, края светятся.
     * Контур — Fresnel: 1 − |n·v| в степени matcapPower, умноженный на rimIntensity.
     */
    private static int shadeVertex(int argb, float x, float y, float z, float nx, float ny, float nz) {
        float ex = SHAPES.eyeX - x, ey = SHAPES.eyeY - y, ez = SHAPES.eyeZ - z;
        float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (el < 1.0e-6f || nl < 1.0e-6f) {
            return argb;
        }
        ex /= el;
        ey /= el;
        ez /= el;
        nx /= nl;
        ny /= nl;
        nz /= nl;

        float ndv = Math.min(1f, Math.abs(nx * ex + ny * ey + nz * ez));
        float fresnel = 1f - ndv;
        float rim = (float) Math.pow(fresnel, matcapPower) * rimIntensity / 100f;

        float hx = LIGHT_X / LIGHT_LEN + ex, hy = LIGHT_Y / LIGHT_LEN + ey, hz = LIGHT_Z / LIGHT_LEN + ez;
        float hl = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (hl > 1.0e-6f) {
            hx /= hl;
            hy /= hl;
            hz /= hl;
        }
        boolean glass = materialMode == 2;
        float spec = (float) Math.pow(Math.abs(nx * hx + ny * hy + nz * hz), glass ? SHININESS_GLASS : SHININESS_METAL);
        float env = 0.5f + 0.5f * ny;

        int tint = ThemeEngine.primaryColor() & 0xFFFFFF;
        int base = argb & 0xFFFFFF;
        int alpha = argb >>> 24;
        float kBase, specW, rimW;
        int specColor;
        if (glass) {
            float clear = 0.2f + 0.8f * fresnel * fresnel;
            alpha = Math.min(255, Math.round(alpha * clear));
            kBase = 0.5f + 0.5f * env;
            specW = 1.2f;
            rimW = 1.4f;
            specColor = 0xFFFFFF;
        } else {
            kBase = 0.35f + 0.65f * env;
            specW = 1.1f;
            rimW = 1.0f;
            specColor = DecorShapes.mix(0xFFFFFF, tint, 0.5f);
        }
        float specScaled = spec * specW;
        float rimScaled = rim * rimW;
        int r = channel(base >> 16 & 255, kBase, specColor >> 16 & 255, specScaled, tint >> 16 & 255, rimScaled);
        int g = channel(base >> 8 & 255, kBase, specColor >> 8 & 255, specScaled, tint >> 8 & 255, rimScaled);
        int bl = channel(base & 255, kBase, specColor & 255, specScaled, tint & 255, rimScaled);
        return alpha << 24 | r << 16 | g << 8 | bl;
    }

    private static int channel(int baseCh, float kBase, int specCh, float spec, int tintCh, float rim) {
        float v = baseCh * kBase + specCh * spec + tintCh * rim;
        return Math.max(0, Math.min(255, Math.round(v)));
    }
}
