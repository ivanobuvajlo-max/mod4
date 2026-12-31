package me.armorhud.render;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/** Текстуры свечения, нарисованные кодом. Создаются при первом обращении и остаются в памяти. */
public final class ProceduralTextures {
    private ProceduralTextures() {
    }

    private static Identifier softGlow, softLight, ringGlow, starSpark, ringLight, starLight, white;

    /** Белый пиксель 1×1: небо рисует цвета вершинами, а текстура нужна только шейдеру. */
    public static Identifier white() {
        if (white == null) {
            NativeImage image = new NativeImage(1, 1, false);
            image.setColorArgb(0, 0, 0xFFFFFFFF);
            white = Identifier.of("armorhud", "procedural/white");
            MinecraftClient.getInstance().getTextureManager().registerTexture(white,
                new NativeImageBackedTexture(() -> "armorhud white", image) {
                    {
                        sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
                            .get(com.mojang.blaze3d.textures.FilterMode.NEAREST);
                    }
                });
        }
        return white;
    }

    private interface Shape {
        /** x и y от -1 до 1; результат — прозрачность 0..1. */
        double alpha(double x, double y);
    }

    public static Identifier softGlow() {
        if (softGlow == null) {
            softGlow = create("soft_glow", 128, (x, y) -> Math.pow(Math.max(0, 1 - Math.hypot(x, y)), 2));
        }
        return softGlow;
    }

    /** Мягкое свечение для слоёв, которые складывают цвет: яркость в RGB, а не в прозрачности. */
    public static Identifier softLight() {
        if (softLight == null) {
            softLight = create("soft_light", 128, (x, y) -> {
                double k = Math.max(0, 1 - Math.hypot(x, y));
                return k * k * (3 - 2 * k);
            }, true);
        }
        return softLight;
    }

    private static Identifier runes;

    /** Геометрический «рунический» контур: два обода, засечки, глифы и звезда. Яркость в RGB. */
    public static Identifier runes() {
        if (runes == null) {
            runes = create("jump_runes", 512, (x, y) -> {
                double r = Math.hypot(x, y), a = Math.atan2(y, x) + Math.PI;
                double v = Math.max(line(r - 0.95), line(r - 0.70));
                if (r > 0.88 && r < 0.95 && line((a % (Math.PI / 24) - Math.PI / 48) * r) > 0.5) {
                    v = 1;
                }
                int cell = (int) (a / (Math.PI / 8)) % 16;
                double u = (a % (Math.PI / 8)) / (Math.PI / 8);
                if (r > 0.74 && r < 0.86 && u > 0.2 && u < 0.8) { // глифы между ободами
                    double h = (r - 0.74) / 0.12;
                    double stroke = line((u - (cell % 3 == 0 ? h : cell % 3 == 1 ? 1 - h : 0.5)) * 0.13);
                    stroke = Math.max(stroke, line(r - (cell % 2 == 0 ? 0.755 : 0.845)));
                    v = Math.max(v, stroke);
                }
                if (r < 0.70) { // два треугольника, образующие шестиконечную звезду
                    for (int k = 0; k < 6; k++) {
                        double n = k * Math.PI / 3;
                        v = Math.max(v, 0.7 * line(x * Math.cos(n) + y * Math.sin(n) - 0.35));
                    }
                }
                return Math.min(1, v);
            }, true);
        }
        return runes;
    }

    private static double line(double distance) {
        return Math.max(0, 1 - Math.abs(distance) / 0.011);
    }

    public static Identifier ringGlow() {
        if (ringGlow == null) {
            ringGlow = create("ring_glow", 128, (x, y) -> {
                double d = Math.hypot(x, y) - 0.72;
                return Math.exp(-d * d / 0.004) + 0.35 * Math.exp(-d * d / 0.03);
            });
        }
        return ringGlow;
    }

    public static Identifier starSpark() {
        if (starSpark == null) {
            starSpark = create("star_spark", 64, (x, y) -> {
                double rays = Math.exp(-Math.abs(x * y) * 40) * Math.max(0, 1 - Math.hypot(x, y));
                double core = Math.pow(Math.max(0, 1 - Math.hypot(x, y) * 3), 2);
                return rays + core;
            });
        }
        return starSpark;
    }

    /** Кольцо для аддитивных слоёв мира: та же форма, но яркость в RGB. */
    public static Identifier ringLight() {
        if (ringLight == null) {
            ringLight = create("ring_light", 256, (x, y) -> {
                double d = Math.hypot(x, y) - 0.72;
                double edge = Math.max(0, Math.min(1, (1 - Math.hypot(x, y)) * 8));
                return (Math.exp(-d * d / 0.0016) + 0.4 * Math.exp(-d * d / 0.022)) * edge;
            }, true);
        }
        return ringLight;
    }

    /** Звёздочка-искра для аддитивных слоёв мира. */
    public static Identifier starLight() {
        if (starLight == null) {
            starLight = create("star_light", 64, (x, y) -> {
                double r = Math.hypot(x, y);
                double rays = Math.exp(-Math.abs(x * y) * 40) * Math.pow(Math.max(0, 1 - r), 1.3);
                double core = Math.pow(Math.max(0, 1 - r * 2.6), 2);
                return rays + core;
            }, true);
        }
        return starLight;
    }

    private static Identifier create(String name, int size, Shape shape) {
        return create(name, size, shape, false);
    }

    private static Identifier create(String name, int size, Shape shape, boolean light) {
        NativeImage image = new NativeImage(size, size, false);
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double x = (px + 0.5) / size * 2 - 1, y = (py + 0.5) / size * 2 - 1;
                // Четыре пробы на пиксель убирают «лесенку» на тонких линиях.
                double sum = 0, q = 0.5 / size;
                for (int s = 0; s < 4; s++) {
                    sum += Math.max(0, Math.min(1, shape.alpha(x + (s % 2 == 0 ? -q : q), y + (s < 2 ? -q : q))));
                }
                int a = (int) (255 * sum / 4);
                image.setColorArgb(px, py, light ? 0xFF000000 | a << 16 | a << 8 | a : a << 24 | 0xFFFFFF);
            }
        }
        Identifier id = Identifier.of("armorhud", "procedural/" + name);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id,
            new NativeImageBackedTexture(() -> "armorhud " + name, image) {
                {
                    // Линейная выборка: вблизи узор не распадается на квадратики.
                    sampler = com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
                        .get(com.mojang.blaze3d.textures.FilterMode.LINEAR);
                }
            });
        return id;
    }
}
