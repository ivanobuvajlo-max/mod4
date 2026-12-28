package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Пышная аура: лента тянется от тебя к врагу под прицелом и вьётся вокруг него.
 * Цель берётся только та, что видит сама игра, а линии перекрываются стенами.
 */
public class Aura {
    public static final String[] NAMES = {"Выкл", "Красная", "Радиация", "Фиолетовая", "Ледяная", "Цвет темы"};
    private static final int[] COLORS = {0, 0xFF2035, 0x6CFF2A, 0xA048FF, 0x40D0FF, 0};

    public static int enemy = 1;
    public static int self = 0;
    public static boolean beam = true;

    private static final float APPEAR = 0.35f; // секунды на появление
    private static LivingEntity target;
    private static float shown;
    private static long lastFrame = System.nanoTime();

    private static int color(int choice) {
        return choice == NAMES.length - 1 ? Theme.rgb() : COLORS[choice];
    }

    public static void render(MinecraftClient client, float delta) {
        long nano = System.nanoTime();
        float seconds = Math.min(0.1f, (nano - lastFrame) / 1_000_000_000f);
        lastFrame = nano;
        double time = (System.currentTimeMillis() % 1_000_000) / 1000.0;

        if (self > 0 && !client.options.getPerspective().isFirstPerson() && !client.player.isInvisible()) {
            wrap(client.player.getLerpedPos(delta), client.player.getHeight(), client.player.getWidth(),
                color(self), 1f, time);
        }

        LivingEntity aimed = enemy > 0 && client.targetedEntity instanceof LivingEntity living
            && living.isAlive() && !living.isInvisible() ? living : null;
        // Новая цель начинает проявляться с нуля, при уводе прицела аура плавно гаснет.
        if (aimed != null && aimed != target) {
            target = aimed;
            shown = 0f;
        }
        if (target == null) {
            return;
        }
        shown = Math.max(0f, Math.min(1f, shown + (aimed != null ? seconds : -seconds) / APPEAR));
        if (enemy == 0 || aimed == null && shown <= 0f || target.isRemoved() || !target.isAlive()
                || target.isInvisible()) {
            target = null;
            return;
        }
        float alpha = shown * shown * (3 - 2 * shown);
        Vec3d feet = target.getLerpedPos(delta);
        wrap(feet, target.getHeight(), target.getWidth(), color(enemy), alpha, time);
        if (beam) {
            Vec3d from = client.player.getLerpedPos(delta).add(0, client.player.getHeight() * 0.55, 0);
            stream(from, feet.add(0, target.getHeight() * 0.5, 0), target.getWidth(), color(enemy), alpha, time);
        }
    }

    /** Три ленты поднимаются по спирали и облегают фигуру. */
    private static void wrap(Vec3d feet, double height, double width, int rgb, float alpha, double time) {
        int steps = Polish.lite() ? 20 : 36;
        for (int strand = 0; strand < 3; strand++) {
            Vec3d previous = null;
            for (int i = 0; i <= steps; i++) {
                double u = i / (double) steps;
                double angle = u * Math.PI * 3.2 + time * 2.6 + strand * Math.PI * 2 / 3;
                double radius = width * 0.75 + 0.07 * Math.sin(u * 14 - time * 5 + strand);
                // Лента проявляется снизу вверх.
                double up = u * height * 1.08 * (0.35 + 0.65 * alpha);
                Vec3d next = feet.add(Math.cos(angle) * radius, up, Math.sin(angle) * radius);
                if (previous != null) {
                    float taper = (float) Math.sin(Math.PI * u);
                    glow(previous, next, rgb, alpha * (0.25f + 0.75f * taper), 0.4f + taper);
                }
                previous = next;
            }
        }
        // Искры всплывают и тают.
        for (int i = 0; i < 14; i++) {
            double life = (time * 0.6 + i * 0.137) % 1.0;
            double angle = i * 2.4 + time * 0.7;
            double radius = width * (0.7 + 0.5 * life);
            Vec3d spark = feet.add(Math.cos(angle) * radius, life * height * 1.2, Math.sin(angle) * radius);
            glow(spark, spark.add(0, 0.07, 0), rgb, alpha * (float) Math.sin(Math.PI * life), 0.8f);
        }
    }

    /** Волнистый поток от игрока к цели: рассеян у начала и плотный у врага. */
    private static void stream(Vec3d from, Vec3d to, double width, int rgb, float alpha, double time) {
        Vec3d way = to.subtract(from);
        double length = way.length();
        if (length < 0.8) {
            return;
        }
        Vec3d forward = way.normalize();
        Vec3d side = new Vec3d(-forward.z, 0, forward.x).normalize();
        Vec3d up = side.crossProduct(forward).normalize();
        double end = 1 - Math.min(0.5, width * 0.75 / length);
        int steps = Polish.lite() ? 14 : 28;
        for (int strand = 0; strand < 3; strand++) {
            Vec3d previous = null;
            for (int i = 0; i <= steps; i++) {
                // Начинаем чуть впереди игрока, чтобы не закрывать обзор.
                double u = 0.18 + (end - 0.18) * alpha * i / steps;
                double angle = u * 9 - time * 6 + strand * Math.PI * 2 / 3;
                double radius = 0.08 + 0.22 * Math.sin(Math.PI * u);
                Vec3d next = from.add(way.multiply(u))
                    .add(side.multiply(Math.cos(angle) * radius))
                    .add(up.multiply(Math.sin(angle) * radius));
                if (previous != null) {
                    glow(previous, next, rgb, alpha * (float) (i / (double) steps) * 0.85f, 0.7f);
                }
                previous = next;
            }
        }
    }

    /** Три слоя: широкий прозрачный ореол, цветная середина и светлая сердцевина. */
    private static void glow(Vec3d a, Vec3d b, int rgb, float alpha, float width) {
        if (!Polish.lite()) {
            Lines.line(a, b, rgb, alpha * 0.18f, 14f * width);
        }
        Lines.line(a, b, rgb, alpha * 0.7f, 5f * width);
        Lines.line(a, b, HandGlow.lighten(rgb), alpha, 1.6f * width);
    }
}
