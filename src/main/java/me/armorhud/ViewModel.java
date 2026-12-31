package me.armorhud;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/**
 * Раздельный ViewModel: размер и место основной руки, второй руки и еды/зелий.
 * Сдвиг делается в пространстве камеры (до поворотов игры), поэтому X — всегда вправо,
 * Y — вверх, Z — к себе. Размер меняется вокруг самого предмета, прямо перед отрисовкой.
 */
public final class ViewModel {
    /** 0 — основная рука, 1 — вторая. */
    public static final int[] SIZE = {100, 100};
    public static final int[] X = new int[2], Y = new int[2], Z = new int[2];

    public static boolean eating = true;
    public static int eatSize = 75;   // %
    public static int eatX, eatY, eatZ;
    public static int eatBob = 50;    // %, 0 — еда не качается

    private static final float STEP = 0.05f;

    private ViewModel() {
    }

    public static void reset() {
        for (int i = 0; i < 2; i++) {
            SIZE[i] = 100;
            X[i] = Y[i] = Z[i] = 0;
        }
        eating = true;
        eatSize = 75;
        eatBob = 50;
        eatX = eatY = eatZ = 0;
    }

    private static int index(Hand hand) {
        return hand == Hand.MAIN_HAND ? 0 : 1;
    }

    /** true, пока именно эта рука ест или пьёт. */
    private static boolean consuming(AbstractClientPlayerEntity player, Hand hand, ItemStack item) {
        return eating && player.isUsingItem() && player.getActiveHand() == hand
            && player.getItemUseTimeLeft() > 0 && item.contains(DataComponentTypes.CONSUMABLE);
    }

    /** В начале отрисовки руки, до любых поворотов. */
    public static void move(MatrixStack matrices, AbstractClientPlayerEntity player, float tickProgress,
            Hand hand, ItemStack item) {
        int i = index(hand);
        matrices.translate(X[i] * STEP, Y[i] * STEP, Z[i] * STEP);
        if (!consuming(player, hand, item)) {
            return;
        }
        matrices.translate(eatX * STEP, eatY * STEP, eatZ * STEP);
        String action = item.getUseAction().name();
        if (!action.equals("EAT") && !action.equals("DRINK")) {
            return;
        }
        float left = player.getItemUseTimeLeft() - tickProgress + 1f;
        float total = Math.max(1, item.getMaxUseTime(player));
        float vanilla = 0f;
        if (left / total < 0.8f) {
            // Та же формула, что у игры: вычитаем её резкие прыжки.
            vanilla = Math.abs((float) Math.cos(left / 4f * Math.PI) * 0.1f);
        }
        // Своё плавное покачивание: мягко нарастает в начале еды.
        float ramp = Math.max(0f, Math.min(1f, (total - left) / 8f));
        float smooth = (float) Math.sin(left * Math.PI / 6.0) * 0.035f * ramp * eatBob / 100f;
        matrices.translate(0f, smooth - vanilla, 0f);
    }

    /** Прямо перед отрисовкой предмета. */
    public static void resize(MatrixStack matrices, AbstractClientPlayerEntity player, Hand hand, ItemStack item) {
        float scale = SIZE[index(hand)] / 100f;
        if (consuming(player, hand, item)) {
            scale *= eatSize / 100f;
        }
        if (scale != 1f) {
            matrices.scale(scale, scale, scale);
        }
    }

    static void load(java.util.Properties p) {
        String[] keys = {"vm.main.", "vm.off."};
        for (int i = 0; i < 2; i++) {
            SIZE[i] = Config.whole(p, keys[i] + "size", SIZE[i], 30, 150);
            X[i] = Config.whole(p, keys[i] + "x", X[i], -20, 20);
            Y[i] = Config.whole(p, keys[i] + "y", Y[i], -20, 20);
            Z[i] = Config.whole(p, keys[i] + "z", Z[i], -20, 20);
        }
        eating = Config.flag(p, "vm.eat", eating);
        eatSize = Config.whole(p, "vm.eat.size", eatSize, 30, 120);
        eatX = Config.whole(p, "vm.eat.x", eatX, -20, 20);
        eatY = Config.whole(p, "vm.eat.y", eatY, -20, 20);
        eatZ = Config.whole(p, "vm.eat.z", eatZ, -20, 20);
        eatBob = Config.whole(p, "vm.eat.bob", eatBob, 0, 100);
    }

    static void save(java.util.Properties p) {
        String[] keys = {"vm.main.", "vm.off."};
        for (int i = 0; i < 2; i++) {
            Config.put(p, keys[i] + "size", SIZE[i]);
            Config.put(p, keys[i] + "x", X[i]);
            Config.put(p, keys[i] + "y", Y[i]);
            Config.put(p, keys[i] + "z", Z[i]);
        }
        Config.put(p, "vm.eat", eating);
        Config.put(p, "vm.eat.size", eatSize);
        Config.put(p, "vm.eat.x", eatX);
        Config.put(p, "vm.eat.y", eatY);
        Config.put(p, "vm.eat.z", eatZ);
        Config.put(p, "vm.eat.bob", eatBob);
    }
}
