package me.armorhud;

import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** PlayerGlow: мягкий контур по силуэту модели. Игра рисует силуэт в буфер контуров, шейдер его размывает. */
public class PlayerGlow {
    public static final String[] NAMES = {"Off", "Self", "Friends", "All"};
    public static final String[] COLOR_NAMES = {"Accent", "Custom", "Gradient"};

    public static int mode = 0;
    public static int intensity = 90; // %
    public static int thickness = 2;   // 1..5
    public static int colorMode = 0;
    public static int saturation = 70; // %
    public static int brightness = 100; // %
    public static int hue = 22;        // градусы для Custom
    public static String friends = ""; // ники через запятую

    /** Нужен ли контур этому игроку в текущем режиме. */
    static boolean wants(MinecraftClient client, PlayerEntity player) {
        if (mode == 0 || client.player == null) {
            return false;
        }
        boolean self = player == client.player;
        return !(player.isInvisible() || player.isSpectator()
            || self && client.options.getPerspective().isFirstPerson()
            || !self && mode == 1
            || mode == 2 && !isFriend(player)
            || !self && player.squaredDistanceTo(client.player) > 48 * 48);
    }

    /**
     * Буфер контуров не проверяет глубину, поэтому свечение включается только игроку,
     * который виден целиком: иначе часть силуэта светилась бы сквозь блоки.
     */
    public static boolean fullyVisible(MinecraftClient client, PlayerEntity player) {
        // 9 лучей на игрока каждый кадр — это тысячи лучей в секунду. Хватает проверки 20 раз в секунду.
        long now = System.currentTimeMillis();
        Sight sight = SEEN.get(player);
        if (sight == null || now - sight.time() >= 50) {
            sight = new Sight(now, trace(client, player));
            SEEN.put(player, sight);
        }
        return sight.visible();
    }

    private record Sight(long time, boolean visible) {}

    private static final java.util.Map<PlayerEntity, Sight> SEEN = new java.util.WeakHashMap<>();

    private static boolean trace(MinecraftClient client, PlayerEntity player) {
        Vec3d eye = ((me.armorhud.mixin.CameraAccessor) client.gameRenderer.getCamera()).armorhud$pos();
        Vec3d feet = new Vec3d(player.getX(), player.getY(), player.getZ());
        Vec3d to = feet.subtract(eye);
        Vec3d side = new Vec3d(-to.z, 0, to.x).normalize().multiply(player.getWidth() * 0.55);
        double h = player.getHeight();
        for (double y : new double[] {0.12, h * 0.5, h - 0.05}) {
            for (int s = -1; s <= 1; s++) {
                var hit = client.world.raycast(new RaycastContext(eye, feet.add(side.multiply(s)).add(0, y, 0),
                    RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, player));
                if (hit.getType() != HitResult.Type.MISS) {
                    return false;
                }
            }
        }
        return true;
    }

    public static int outline(MinecraftClient client, PlayerEntity player) {
        return wants(client, player) && fullyVisible(client, player) ? 0xFF000000 | color(0) : 0;
    }

    public static boolean isFriend(PlayerEntity player) {
        String name = player.getName().getString().toLowerCase(Locale.ROOT);
        if (parsedFrom != friends) {
            parsedFrom = friends;
            PARSED.clear();
            for (String friend : friends.split(",")) {
                if (!friend.isBlank()) {
                    PARSED.add(friend.strip().toLowerCase(Locale.ROOT));
                }
            }
        }
        return PARSED.contains(name);
    }

    private static final java.util.Set<String> PARSED = new java.util.HashSet<>();
    private static String parsedFrom;

    static int color(double t) {
        return switch (colorMode) {
            case 1 -> java.awt.Color.HSBtoRGB(hue / 360f, saturation / 100f, brightness / 100f) & 0xFFFFFF;
            case 2 -> java.awt.Color.HSBtoRGB(
                (float) (((hue / 360.0 + t * 0.25 + System.currentTimeMillis() % 6_000 / 6_000.0) % 1.0 + 1.0) % 1.0),
                saturation / 100f, brightness / 100f) & 0xFFFFFF;
            default -> Theme.rgb();
        };
    }
}
