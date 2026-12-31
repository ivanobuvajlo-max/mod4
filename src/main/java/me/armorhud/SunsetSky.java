package me.armorhud;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.armorhud.mixin.RenderLayerAccessor;
import me.armorhud.mixin.RenderPipelinesAccessor;
import me.armorhud.render.ProceduralTextures;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/**
 * Процедурное небо вместо PNG-панорам: 12 пресетов из Sky рисуются кодом через OpenGL.
 * Купол состоит из пяти слоёв (зенит → верх → середина → горизонт → нижняя дымка),
 * а DeepSky добавляет Млечный Путь, туманности, сияние, солнце, звёзды и чёрную дыру.
 * Белая текстура 1×1 создаётся в памяти (ProceduralTextures.white) — цвет несут вершины.
 * Пайплайн без отсечения граней, без записи и проверки глубины; формат вершин
 * POSITION_TEXTURE_COLOR с плавной интерполяцией цветов между вершинами.
 * Старое публичное API (NAMES, selected, shimmer, rotation, brightness, horizon,
 * scan, name, step, active, horizon, horizonColor) сохранено для остального мода.
 */
public class SunsetSky {
    /** Имена небес: совпадает со списком пресетов Sky (для меню и подсказок). */
    public static String[] NAMES = Sky.NAMES;
    /** Старое поле выбора панорамы: оставлено для совместимости и чтения старых конфигов. */
    public static String selected = "";
    /** Панорама, убранная пресетом «Эстетик»: старые конфиги. */
    public static String remembered = "";
    public static boolean shimmer = true;
    public static int rotation = 20;    // % скорости вращения звёздного купола
    public static int brightness = 100; // % — зеркало Sky.brightness для тумана и клавиш
    public static int horizon = 0;      // % — поднимает или опускает линию градиента

    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelinesAccessor.armorhud$texturedSnippet())
        .withLocation(Identifier.of("armorhud", "pipeline/sky_procedural"))
        .withBlend(BlendFunction.TRANSLUCENT)
        .withCull(false)
        .withDepthWrite(false)
        .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
        .build();

    private static RenderLayer layer;
    private static double angle;
    private static long angleAt = System.currentTimeMillis();

    /** Больше не сканирует PNG: список небес — пресеты Sky. */
    public static void scan() {
        NAMES = Sky.NAMES;
    }

    public static String name() {
        int i = Math.max(0, Math.min(Sky.NAMES.length - 1, Sky.preset));
        return Sky.NAMES[i];
    }

    public static void step(int direction) {
        Sky.changePreset(direction);
    }

    /** Включён ли процедурный пресет (0 — «Обычное» небо). */
    public static boolean active() {
        return Sky.preset != 0;
    }

    /** Текущий цвет горизонта без яркости: по нему синхронизируется туман. */
    public static int horizonColor() {
        return Sky.rawHorizon();
    }

    /** Цвет горизонта 0xRRGGBB (для Ambience и старого API). */
    static int horizon() {
        return horizonColor() & 0xFFFFFF;
    }

    private static RenderLayer layer() {
        if (layer == null) {
            Identifier white = ProceduralTextures.white();
            layer = RenderLayerAccessor.armorhud$of("armorhud_sky_procedural", RenderSetup.builder(PIPELINE)
                .texture("Sampler0", white, () -> RenderSystem.getSamplerCache().get(FilterMode.NEAREST))
                .build());
        }
        return layer;
    }

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.world == null || client.world.getRegistryKey() != World.OVERWORLD || !active()) {
            return;
        }
        long now = System.currentTimeMillis();
        long dt = Math.max(0L, Math.min(100L, now - angleAt));
        angleAt = now;
        // Звёздный купол медленно вращается; ползунок «Вращение неба» задаёт скорость.
        int rot = Math.max(0, Math.min(100, rotation));
        double speed = 0.0015 + rot / 100.0 * 0.0105;
        angle = (angle + dt * 0.001 * speed) % (Math.PI * 2);

        float breath = 1f;
        if (shimmer && !Polish.lite()) {
            breath = 0.94f + 0.06f * (float) Math.sin((now % 12_000L) / 12_000.0 * Math.PI * 2);
        }
        DeepSky.prepare(now, (float) angle, breath);

        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_TEXTURE_COLOR);
        DeepSky.buildSky(buffer);
        layer().draw(buffer.end());
    }
}
