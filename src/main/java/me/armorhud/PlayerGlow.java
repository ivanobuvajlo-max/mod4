package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Мягкое свечение вокруг игроков. Обычная отрисовка: за стенами не видно. */
public class PlayerGlow {
    public static final String[] NAMES = {"Выкл", "Только я", "Все видимые"};
    public static int mode = 0;

    public static void render(MinecraftClient client, float delta) {
        if (mode == 0) {
            return;
        }
        for (PlayerEntity player : client.world.getPlayers()) {
            boolean self = player == client.player;
            if (player.isInvisible() || player.isSpectator()
                    || self && client.options.getPerspective().isFirstPerson()
                    || !self && (mode == 1 || player.squaredDistanceTo(client.player) > 32 * 32)) {
                continue;
            }
            halo(player.getLerpedPos(delta), player.getHeight(), client.gameRenderer.getCamera().getYaw());
        }
    }

    /**
     * Мягкий ореол: плоские слои чуть позади игрока (от камеры), от яркого к прозрачному.
     * Середину закрывает сам игрок, за стенами ореол не виден.
     */
    private static void halo(Vec3d feet, double height, float cameraYaw) {
        double time = System.currentTimeMillis() % 1_000_000 / 1000.0;
        double breath = 0.5 + 0.5 * Math.sin(time * 2.2);
        double yaw = Math.toRadians(cameraYaw);
        Vec3d right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3d back = feet.add(-Math.sin(yaw) * 0.4, 0, Math.cos(yaw) * 0.4);
        int rgb = HitParticles.color();
        int layers = Polish.lite() ? 5 : 9;
        int points = Polish.lite() ? 16 : 28;
        for (int layer = 0; layer < layers; layer++) {
            double from = layer / (double) layers, to = (layer + 1) / (double) layers;
            double fade = 1 - (from + to) / 2;
            int alpha = (int) ((120 + 40 * breath) * fade * fade);
            if (alpha < 4) {
                continue;
            }
            DrawStyle style = DrawStyle.filled(alpha << 24 | rgb);
            double inner = 0.22 + from * (0.6 + 0.08 * breath);
            double outer = 0.22 + to * (0.6 + 0.08 * breath);
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points, b = Math.PI * 2 * (i + 1) / points;
                GizmoDrawing.quad(edge(back, right, height, inner, a), edge(back, right, height, outer, a),
                    edge(back, right, height, outer, b), edge(back, right, height, inner, b), style);
            }
        }
    }

    /** Точка на контуре «капсулы» вокруг тела. */
    private static Vec3d edge(Vec3d feet, Vec3d right, double height, double radius, double angle) {
        double sin = Math.sin(angle);
        double middle = sin >= 0 ? height - 0.3 : 0.3;
        return feet.add(right.multiply(Math.cos(angle) * radius)).add(0, middle + sin * radius, 0);
    }
}
