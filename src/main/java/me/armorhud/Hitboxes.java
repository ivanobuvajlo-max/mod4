package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Неоновые хитбоксы вместо белых линий. С проверкой глубины: сквозь стены не видны. */
public final class Hitboxes {
    private Hitboxes() {
    }

    public static final String[] STYLES = {"Corners", "Outline"};
    public static final String[] COLORS = {"Тема", "Белый", "Красный", "Зелёный"};
    public static boolean enabled = false;
    public static boolean always = false;
    public static int style = 0, color = 0;
    public static int thickness = 2; // 1..5

    private static final Entity[] SEEN = new Entity[64];
    private static final long[] AT = new long[64];
    private static int next;

    /** Игра собралась рисовать хитбокс (F3+B): запоминаем существо. */
    public static void seen(Entity entity) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < SEEN.length; i++) {
            if (SEEN[i] == entity) {
                AT[i] = now;
                return;
            }
        }
        next = (next + 1) % SEEN.length;
        SEEN[next] = entity;
        AT[next] = now;
    }

    static void render(MinecraftClient client, float delta) {
        if (!enabled || client.world == null || client.player == null) {
            return;
        }
        BufferBuilder b = Fx.begin();
        if (always) {
            for (Entity e : client.world.getEntities()) {
                if (e != client.player && e instanceof LivingEntity && !e.isInvisible()
                        && e.squaredDistanceTo(client.player) < 32 * 32) {
                    draw(b, e, delta);
                }
            }
        } else {
            long now = System.currentTimeMillis();
            for (int i = 0; i < SEEN.length; i++) {
                if (SEEN[i] != null && now - AT[i] < 100 && !SEEN[i].isRemoved()) {
                    draw(b, SEEN[i], delta);
                } else if (now - AT[i] > 1000) {
                    SEEN[i] = null; // не держим ушедших существ в памяти
                }
            }
        }
        Fx.end(b, Fx.solid());
    }

    private static void draw(BufferBuilder b, Entity e, float delta) {
        Vec3d at = e.getLerpedPos(delta);
        Box box = e.getBoundingBox();
        double hx = box.getLengthX() / 2, hz = box.getLengthZ() / 2, h = box.getLengthY();
        int top = color == 0 ? Theme.rgb() & 0xFFFFFF : color == 1 ? 0xFFFFFF : color == 2 ? 0xFF4050 : 0x50FF90;
        int low = Solid.mix(top, 0xFFFFFF, 0.45);
        double w = 0.008 * thickness;
        double part = style == 0 ? 0.25 : 1.0;
        for (int corner = 0; corner < 8; corner++) {
            int sx = (corner & 1) == 0 ? -1 : 1, sy = (corner & 2) == 0 ? 0 : 1, sz = (corner & 4) == 0 ? -1 : 1;
            double x = at.x + sx * hx, y = at.y + sy * h, z = at.z + sz * hz;
            int c = sy == 0 ? low : top;
            // Полный контур рисует каждое ребро один раз: только из «младшего» конца.
            if (style == 0 || sx < 0) {
                Fx.seg(b, x, y, z, x - sx * hx * 2 * part, y, z, w, w, c, c, 1, 1);
            }
            if (style == 0 || sz < 0) {
                Fx.seg(b, x, y, z, x, y, z - sz * hz * 2 * part, w, w, c, c, 1, 1);
            }
            if (style == 0 || sy == 0) {
                Fx.seg(b, x, y, z, x, y + (sy == 0 ? h : -h) * part, z, w, w, c,
                    style == 0 ? c : top, 1, 1);
            }
        }
    }

    static void clear() {
        java.util.Arrays.fill(SEEN, null);
    }
}
