package me.armorhud;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Своя панорама заката: текстурированная сфера, рисуется вместе с небом, позади всего мира. */
public class SunsetSky {
    public static final String[] NAMES = {"Обычное", "Розовый закат", "Бирюзовое сияние",
        "Фиолетовая галактика", "Синяя галактика", "Красная туманность", "Зелёное сияние",
        "Розовое сияние", "Золотой рассвет", "Огненный закат", "Ясный день", "Лунная ночь", "Кровавая луна"};
    private static final String[] FILES = {"", "sunset", "aurora", "galaxy_violet", "galaxy_blue",
        "galaxy_red", "aurora_green", "aurora_pink", "dawn_gold", "sunset_fire", "day_clear",
        "moon_night", "blood_moon"};
    /** Основной цвет неба под панорамой: от него зависит дымка у горизонта. */
    public static final int[] BASE = {0, 0xFF5C74B4, 0xFF071026, 0xFF140C34, 0xFF06183A, 0xFF2C0816,
        0xFF061E26, 0xFF1C0A30, 0xFF6082BA, 0xFF461E56, 0xFF3E7EDE, 0xFF0A183A, 0xFF2C060E};
    public static int kind = 0;
    public static boolean shimmer = true;

    public static boolean active() {
        return kind > 0;
    }

    private static final int STEPS = 48, RINGS = 32;
    private static final float RADIUS = 8f;

    public static void render() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!active() || client.world == null || client.world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        // Облака очень медленно плывут по кругу.
        double drift = System.currentTimeMillis() % 4_800_000 / 4_800_000.0 * Math.PI * 2;
        for (int r = 0; r < RINGS; r++) {
            for (int s = 0; s < STEPS; s++) {
                vertex(buffer, s, r, drift);
                vertex(buffer, s, r + 1, drift);
                vertex(buffer, s + 1, r + 1, drift);
                vertex(buffer, s + 1, r, drift);
            }
        }
        // Слой луча маяка: чистая текстура без освещения; полупрозрачный вариант не пишет глубину.
        RenderLayers.beaconBeam(Identifier.of("armorhud", "textures/sky/" + FILES[kind] + ".png"), true).draw(buffer.end());
        if (shimmer && !Polish.lite()) {
            flowLayer(drift);
        }
    }

    /** Второй прозрачный слой плывёт навстречу и волнами меняет оттенок. */
    private static void flowLayer(double drift) {
        BufferBuilder buffer = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS,
            VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        // Один круг за час; целые множители дают периоды в минуты и без рывка на стыке.
        double time = System.currentTimeMillis() % 3_600_000 / 3_600_000.0 * Math.PI * 2;
        for (int r = 0; r < RINGS / 2; r++) {
            for (int s = 0; s < STEPS; s++) {
                wave(buffer, s, r, drift, time);
                wave(buffer, s, r + 1, drift, time);
                wave(buffer, s + 1, r + 1, drift, time);
                wave(buffer, s + 1, r, drift, time);
            }
        }
        RenderLayers.beaconBeam(Identifier.of("armorhud", "textures/sky/" + FILES[kind] + ".png"), true).draw(buffer.end());
    }

    private static void wave(BufferBuilder buffer, int s, int r, double drift, double time) {
        float u = s / (float) STEPS, v = r / (float) RINGS;
        double az = u * Math.PI * 2 + drift, el = Math.PI / 2 - v * Math.PI;
        // Целое число волн по кругу, чтобы не было шва.
        double turn = u * Math.PI * 2;
        double glow = Math.max(0, Math.sin(turn * 3 + time * 24 + Math.sin(el * 5 - time * 16) * 2));
        int alpha = (int) (110 * glow * Math.max(0, Math.sin(el)));
        int red = 200 + (int) (55 * Math.sin(time * 10 + turn));
        int green = 200 + (int) (55 * Math.sin(time * 7 + turn * 2 + 2));
        float bend = (float) (0.012 * Math.sin(turn * 4 + time * 20));
        float radius = RADIUS * 0.985f;
        buffer.vertex((float) (Math.cos(az) * Math.cos(el)) * radius, (float) Math.sin(el) * radius,
                (float) (Math.sin(az) * Math.cos(el)) * radius)
            .color(red, green, 255, alpha)
            .texture(u + bend, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }

    private static void vertex(BufferBuilder buffer, int s, int r, double drift) {
        float u = s / (float) STEPS, v = r / (float) RINGS;
        double az = u * Math.PI * 2 + drift, el = Math.PI / 2 - v * Math.PI;
        buffer.vertex((float) (Math.cos(az) * Math.cos(el)) * RADIUS, (float) Math.sin(el) * RADIUS,
                (float) (Math.sin(az) * Math.cos(el)) * RADIUS)
            .color(255, 255, 255, 255)
            .texture(u, v)
            .overlay(0, 10)
            .light(240, 240)
            .normal(0f, 1f, 0f);
    }
}
