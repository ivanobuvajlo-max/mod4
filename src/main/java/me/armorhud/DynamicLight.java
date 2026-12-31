package me.armorhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.LightType;

/**
 * «Живой» свет без перестройки чанков.
 * Lightmap знает только уровень света, но не место, поэтому:
 * - мобы, предметы и рука получают настоящий свет через lightmap (EntityLightMixin);
 * - блоки подсвечиваются мягким аддитивным слоем по открытым граням вокруг игрока.
 * Грани кэшируются в массивах и пересканируются при шаге на другой блок или раз в полсекунды.
 */
public final class DynamicLight {
    private DynamicLight() {
    }

    public static boolean enabled = true;
    public static boolean aura = false;
    public static boolean ground = true;
    public static int radius = 10;     // блоки, 8..12
    public static int strength = 100;  // %

    private static final int MAX_FACES = 3600, MAX_SPOTS = 24;
    private static final int UP = 0, DOWN = 1, NORTH = 2, SOUTH = 3, WEST = 4, EAST = 5;

    private static final int[] FX = new int[MAX_FACES], FY = new int[MAX_FACES], FZ = new int[MAX_FACES];
    private static final byte[] DIR = new byte[MAX_FACES];
    private static final float[] TOP = new float[MAX_FACES], DIM = new float[MAX_FACES];
    private static int faces;

    private static final double[] SX = new double[MAX_SPOTS], SY = new double[MAX_SPOTS], SZ = new double[MAX_SPOTS],
        SR = new double[MAX_SPOTS], SK = new double[MAX_SPOTS];
    private static final int[] SC = new int[MAX_SPOTS];
    private static int spots;

    private static final BlockPos.Mutable POS = new BlockPos.Mutable(), NEAR = new BlockPos.Mutable();
    private static ClientWorld scanned;
    private static int scanX, scanY, scanZ, scanRange;
    private static long scanAt, lastNanos;

    private static Item mainItem, offItem;
    private static boolean mainEnchanted, offEnchanted;
    private static int mainReach, mainColor, offReach, offColor;

    private static float power, reach = 10;
    private static float red = 255, green = 190, blue = 120;

    public static void render(MinecraftClient client) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || Ultra.enabled || Boost.level() >= 3 || player.isSpectator()) {
            power = 0;
            scanned = null;
            return;
        }

        held(player);
        boolean main = mainReach >= offReach;
        int want = enabled ? (main ? mainReach : offReach) : 0;
        float ease = 1f - (float) Math.exp(-dt * 6f);
        if (want > 0) {
            int color = main ? mainColor : offColor;
            // Из темноты цвет берётся сразу, при смене предмета перетекает плавно.
            float blend = power < 0.02f ? 1f : ease;
            red += ((color >> 16 & 255) - red) * blend;
            green += ((color >> 8 & 255) - green) * blend;
            blue += ((color & 255) - blue) * blend;
            reach += (want - reach) * blend;
        }
        power += ((want > 0 ? 1f : 0f) - power) * ease;
        if (power < 0.005f) {
            power = 0;
        }

        float delta = client.getRenderTickCounter().getTickProgress(false);
        double px = MathHelper.lerp((double) delta, player.lastX, player.getX());
        double py = MathHelper.lerp((double) delta, player.lastY, player.getY());
        double pz = MathHelper.lerp((double) delta, player.lastZ, player.getZ());

        spots = 0;
        if (enabled && aura) {
            spot(px, py + 0.1, pz, 3.2, Theme.rgb(), 0.3);
        }
        if (ground) {
            JumpWave.lights();
            Bubbles.lights();
            HitFx.lights();
        }
        if (power == 0 && spots == 0) {
            return;
        }

        int range = power > 0 ? (int) Math.ceil(reach) : 8;
        int bx = MathHelper.floor(px), by = MathHelper.floor(py), bz = MathHelper.floor(pz);
        long ms = System.currentTimeMillis();
        if (world != scanned || bx != scanX || by != scanY || bz != scanZ || range > scanRange || ms - scanAt > 500) {
            scan(world, bx, by, bz, range);
            scanAt = ms;
        }

        BufferBuilder b = Fx.begin();
        if (power > 0) {
            area(b, px, py + 1.2, pz);
        }
        // Без Bloom: большие поверхности засветили бы весь кадр.
        var built = b.endNullable();
        if (built != null) {
            Fx.solid().draw(built);
        }
        if (spots > 0) {
            b = Fx.begin();
            for (int s = 0; s < spots; s++) {
                pool(b, s);
            }
            built = b.endNullable();
            if (built != null) {
                Fx.soft().draw(built);
            }
        }
    }

    /** Световое пятно на верхних гранях под точкой (x, y, z). */
    static void spot(double x, double y, double z, double r, int rgb, double k) {
        if (spots < MAX_SPOTS && k > 0.01 && r > 0.1) {
            SX[spots] = x;
            SY[spots] = y;
            SZ[spots] = z;
            SR[spots] = r;
            SC[spots] = rgb;
            SK[spots] = k;
            spots++;
        }
    }

    /** Уровень света lightmap (0..15) для сущности рядом с игроком. */
    public static int entityLight(Entity entity) {
        if (power <= 0) {
            return 0;
        }
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return 0;
        }
        double dx = entity.getX() - player.getX(), dy = entity.getY() - player.getY(), dz = entity.getZ() - player.getZ();
        double near = 1 - Math.sqrt(dx * dx + dy * dy + dz * dz) / reach;
        return near <= 0 ? 0 : (int) Math.min(15, 14 * power * near * Math.min(1.2, strength / 100.0) + 0.5);
    }

    private static void held(ClientPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        boolean enchanted = stack.hasEnchantments();
        if (stack.getItem() != mainItem || enchanted != mainEnchanted) {
            mainItem = stack.getItem();
            mainEnchanted = enchanted;
            mainColor = color(mainItem, enchanted);
        }
        mainReach = reachOf(mainColor);
        stack = player.getOffHandStack();
        enchanted = stack.hasEnchantments();
        if (stack.getItem() != offItem || enchanted != offEnchanted) {
            offItem = stack.getItem();
            offEnchanted = enchanted;
            offColor = color(offItem, enchanted);
        }
        offReach = reachOf(offColor);
    }

    /** Старший байт цвета хранит, насколько радиус меньше настроенного. */
    private static int reachOf(int color) {
        return color == 0 ? 0 : Math.max(8, radius - (color >>> 24 & 15));
    }

    private static int light(int weaker, int rgb) {
        return (16 | weaker) << 24 | rgb;
    }

    private static int color(Item item, boolean enchanted) {
        String id = Registries.ITEM.getId(item).getPath();
        if (id.startsWith("soul_") && (id.endsWith("torch") || id.endsWith("lantern") || id.endsWith("campfire"))) {
            return light(1, 0x5FD8FF);
        }
        if (id.equals("sea_lantern")) {
            return light(0, 0x9FE8F0);
        }
        if (id.equals("redstone_torch")) {
            return light(2, 0xFF4A3A);
        }
        if (id.equals("end_rod") || id.equals("beacon") || id.equals("nether_star")) {
            return light(0, 0xE8F0FF);
        }
        if (id.endsWith("lantern") || id.equals("glowstone") || id.equals("shroomlight")
                || id.equals("jack_o_lantern") || id.equals("lava_bucket") || id.equals("campfire")) {
            return light(0, 0xFFB45E);
        }
        if (id.endsWith("torch") || id.equals("blaze_rod") || id.equals("blaze_powder")
                || id.equals("glowstone_dust") || id.equals("glow_berries")) {
            return light(1, 0xFFAA50);
        }
        if (id.endsWith("froglight")) {
            return light(0, id.startsWith("verdant") ? 0xA8FFB0 : id.startsWith("pearlescent") ? 0xF0B0FF : 0xFFE08A);
        }
        if (id.startsWith("amethyst") || id.endsWith("amethyst_bud") || id.equals("end_crystal")) {
            return light(2, 0xB98CFF);
        }
        if (enchanted && (id.endsWith("_sword") || id.endsWith("_axe") || id.endsWith("_spear")
                || id.equals("mace") || id.equals("trident") || id.equals("bow") || id.equals("crossbow"))) {
            return light(2, 0xA070FF);
        }
        return 0;
    }

    private static void scan(ClientWorld world, int cx, int cy, int cz, int range) {
        scanned = world;
        scanX = cx;
        scanY = cy;
        scanZ = cz;
        scanRange = range;
        faces = 0;
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                if (dx * dx + dz * dz > (range + 1) * (range + 1)) {
                    continue;
                }
                for (int dy = -4; dy <= 5; dy++) {
                    int x = cx + dx, y = cy + dy, z = cz + dz;
                    VoxelShape shape = shape(world, POS.set(x, y, z));
                    if (shape.isEmpty() || !wide(shape)) {
                        continue;
                    }
                    float top = (float) shape.getMax(Direction.Axis.Y);
                    if (top > 1f) {
                        continue;
                    }
                    boolean open = top < 1f;
                    if (!open) {
                        VoxelShape above = shape(world, NEAR.set(x, y + 1, z));
                        open = above.isEmpty() || above.getMin(Direction.Axis.Y) > 0 || !wide(above);
                    }
                    if (open) {
                        face(world, x, y, z, UP, top, x, top < 1f ? y : y + 1, z);
                    }
                    if (top < 1f || shape.getMin(Direction.Axis.Y) > 0) {
                        continue; // боковые грани только у полных блоков
                    }
                    side(world, x, y, z, DOWN, x, y - 1, z);
                    // Только стороны, обращённые к игроку.
                    if (dz > 0) {
                        side(world, x, y, z, NORTH, x, y, z - 1);
                    }
                    if (dz < 0) {
                        side(world, x, y, z, SOUTH, x, y, z + 1);
                    }
                    if (dx > 0) {
                        side(world, x, y, z, WEST, x - 1, y, z);
                    }
                    if (dx < 0) {
                        side(world, x, y, z, EAST, x + 1, y, z);
                    }
                }
            }
        }
    }

    private static VoxelShape shape(ClientWorld world, BlockPos pos) {
        return world.getBlockState(pos).getCollisionShape(world, pos);
    }

    private static boolean wide(VoxelShape s) {
        return s.getMin(Direction.Axis.X) <= 0 && s.getMax(Direction.Axis.X) >= 1
            && s.getMin(Direction.Axis.Z) <= 0 && s.getMax(Direction.Axis.Z) >= 1;
    }

    private static void side(ClientWorld world, int x, int y, int z, int dir, int nx, int ny, int nz) {
        VoxelShape near = shape(world, NEAR.set(nx, ny, nz));
        if (near.isEmpty() || !wide(near) || near.getMin(Direction.Axis.Y) > 0 || near.getMax(Direction.Axis.Y) < 1) {
            face(world, x, y, z, dir, 1f, nx, ny, nz);
        }
    }

    private static void face(ClientWorld world, int x, int y, int z, int dir, float top, int ax, int ay, int az) {
        if (faces >= MAX_FACES) {
            return;
        }
        NEAR.set(ax, ay, az);
        // На свету отблеск слабее, в темноте — в полную силу.
        long time = world.getTimeOfDay() % 24000L;
        float sky = world.getLightLevel(LightType.SKY, NEAR) / 15f * (time < 12500L || time > 23500L ? 1f : 0.2f);
        float lit = Math.max(world.getLightLevel(LightType.BLOCK, NEAR) / 15f, sky);
        FX[faces] = x;
        FY[faces] = y;
        FZ[faces] = z;
        DIR[faces] = (byte) dir;
        TOP[faces] = top;
        DIM[faces] = 1f - 0.7f * lit;
        faces++;
    }

    /** Свет от предмета в руке: яркость в каждой вершине зависит от расстояния до источника. */
    private static void area(BufferBuilder b, double lx, double ly, double lz) {
        int rgb = (int) red << 16 | (int) green << 8 | (int) blue;
        double gain = 0.17 * power * strength / 100.0, inv = 1.0 / (reach * reach), e = 0.004;
        for (int i = 0; i < faces; i++) {
            double x0 = FX[i], y0 = FY[i], z0 = FZ[i], x1 = x0 + 1, z1 = z0 + 1, y1 = y0 + TOP[i];
            double k = gain * DIM[i];
            switch (DIR[i]) {
                case UP -> {
                    if (ly > y1) {
                        y1 += e;
                        quad(b, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, lx, ly, lz, inv, rgb, k);
                    }
                }
                case DOWN -> {
                    if (ly < y0) {
                        double y = y0 - e;
                        quad(b, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1, lx, ly, lz, inv, rgb, k * 0.7);
                    }
                }
                case NORTH -> {
                    if (lz < z0) {
                        double z = z0 - e;
                        quad(b, x0, y0, z, x0, y1, z, x1, y1, z, x1, y0, z, lx, ly, lz, inv, rgb, k * 0.8);
                    }
                }
                case SOUTH -> {
                    if (lz > z1) {
                        double z = z1 + e;
                        quad(b, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, lx, ly, lz, inv, rgb, k * 0.8);
                    }
                }
                case WEST -> {
                    if (lx < x0) {
                        double x = x0 - e;
                        quad(b, x, y0, z0, x, y0, z1, x, y1, z1, x, y1, z0, lx, ly, lz, inv, rgb, k * 0.75);
                    }
                }
                default -> {
                    if (lx > x1) {
                        double x = x1 + e;
                        quad(b, x, y0, z0, x, y1, z0, x, y1, z1, x, y0, z1, lx, ly, lz, inv, rgb, k * 0.75);
                    }
                }
            }
        }
    }

    private static void quad(BufferBuilder b, double ax, double ay, double az, double bx, double by, double bz,
            double cx, double cy, double cz, double dx, double dy, double dz,
            double lx, double ly, double lz, double inv, int rgb, double k) {
        double ka = fall(ax - lx, ay - ly, az - lz, inv), kb = fall(bx - lx, by - ly, bz - lz, inv);
        double kc = fall(cx - lx, cy - ly, cz - lz, inv), kd = fall(dx - lx, dy - ly, dz - lz, inv);
        if (ka + kb + kc + kd <= 0) {
            return;
        }
        Fx.p(b, ax, ay, az, rgb, ka * k);
        Fx.p(b, bx, by, bz, rgb, kb * k);
        Fx.p(b, cx, cy, cz, rgb, kc * k);
        Fx.p(b, dx, dy, dz, rgb, kd * k);
    }

    private static double fall(double dx, double dy, double dz, double inv) {
        double q = 1 - (dx * dx + dy * dy + dz * dz) * inv;
        return q <= 0 ? 0 : q * q;
    }

    /** Круглое пятно: грань обрезается по квадрату пятна, градиент берётся из мягкой текстуры. */
    private static void pool(BufferBuilder b, int s) {
        double cx = SX[s], cz = SZ[s], r = SR[s], half = 0.5 / r;
        for (int i = 0; i < faces; i++) {
            if (DIR[i] != UP) {
                continue;
            }
            double y = FY[i] + TOP[i], height = SY[s] - y;
            if (height < -0.3 || height > 2.5) {
                continue;
            }
            double x0 = Math.max(FX[i], cx - r), x1 = Math.min(FX[i] + 1, cx + r);
            double z0 = Math.max(FZ[i], cz - r), z1 = Math.min(FZ[i] + 1, cz + r);
            if (x0 >= x1 || z0 >= z1) {
                continue;
            }
            double k = SK[s] * DIM[i] * (1 - Math.max(0, height - 0.2) / 2.5);
            float u0 = (float) (0.5 + (x0 - cx) * half), u1 = (float) (0.5 + (x1 - cx) * half);
            float v0 = (float) (0.5 + (z0 - cz) * half), v1 = (float) (0.5 + (z1 - cz) * half);
            y += 0.008;
            Fx.v(b, x0, y, z0, u0, v0, SC[s], k);
            Fx.v(b, x0, y, z1, u0, v1, SC[s], k);
            Fx.v(b, x1, y, z1, u1, v1, SC[s], k);
            Fx.v(b, x1, y, z0, u1, v0, SC[s], k);
        }
    }
}
