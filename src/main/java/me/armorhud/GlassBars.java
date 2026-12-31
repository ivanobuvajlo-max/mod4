package me.armorhud;

import me.armorhud.render.AnimationEngine;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** Стеклянные полоски здоровья, брони, голода и опыта вместо ванильных значков. */
public class GlassBars {
    public static boolean enabled = true;

    private static final int WIDTH = 86, HEIGHT = 10;

    /** Полоска с плавным движением и «призрачным» следом урона; текст пересобирается только при изменении. */
    private static final class Bar {
        float shown = -1f, ghost = -1f;
        long changed;
        float goalBefore;
        int key = Integer.MIN_VALUE;
        String text = "";

        void move(float goal, float dt, long now) {
            if (shown < 0f) {
                shown = goal;
                ghost = goal;
            }
            if (goal < goalBefore - 0.001f) {
                changed = now; // получен урон: след ждёт и только потом догоняет
            }
            goalBefore = goal;
            shown = AnimationEngine.smooth(shown, goal, 14f, dt);
            if (ghost < shown) {
                ghost = shown;
            } else if (now - changed > 350) {
                ghost = AnimationEngine.smooth(ghost, shown, 5f, dt);
            }
        }
    }

    private static final Bar HEALTH = new Bar(), FOOD = new Bar(), ARMOR = new Bar(), XP = new Bar();

    public static void register() {
        replace(VanillaHudElements.HEALTH_BAR, (context, client) -> {
            context.getMatrices().pushMatrix();
            // Место и размер из редактора HUD. Низ по центру (над хотбаром) остаётся на месте.
            float scale = HudGroup.BARS.scale / 100f;
            float cx = context.getScaledWindowWidth() / 2f, bottom = context.getScaledWindowHeight() - 22;
            context.getMatrices().translate(cx + HudGroup.BARS.dx, bottom + HudGroup.BARS.dy);
            context.getMatrices().scale(scale, scale);
            context.getMatrices().translate(-cx, -bottom);
            draw(context, client);
            context.getMatrices().popMatrix();
        });
        replace(VanillaHudElements.ARMOR_BAR, (context, client) -> { });
        replace(VanillaHudElements.FOOD_BAR, (context, client) -> { });
        HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            // Верхом остаётся ванильная полоса опыта, значит и цифра уровня нужна ванильная.
            if (!active(client) || client.player.hasVehicle()) {
                vanilla.render(context, counter);
            }
        });
        // Пузыри воздуха и название предмета поднимаем, чтобы не лезли на стеклянные полоски.
        lift(VanillaHudElements.AIR_BAR, 5, client -> !(client.player.getVehicle() instanceof LivingEntity));
        lift(VanillaHudElements.HELD_ITEM_TOOLTIP, 4, client -> client.player.getArmor() > 0);
        HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            // Верхом полоска нужна для прыжка лошади — оставляем ванильную.
            if (!active(client) || client.player.hasVehicle()) {
                vanilla.render(context, counter);
            }
        });
    }

    private static void lift(Identifier id, int pixels, java.util.function.Predicate<MinecraftClient> needed) {
        HudElementRegistry.replaceElement(id, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (!active(client) || !needed.test(client)) {
                vanilla.render(context, counter);
                return;
            }
            context.getMatrices().pushMatrix();
            // Увеличенные полоски выше — поднимаем соседей ещё.
            float grown = Math.max(0, HudGroup.BARS.scale - 100) / 100f * 32f;
            context.getMatrices().translate(0f, -pixels - grown);
            vanilla.render(context, counter);
            context.getMatrices().popMatrix();
        });
    }

    private interface Painter {
        void paint(DrawContext context, MinecraftClient client);
    }

    private static void replace(Identifier id, Painter painter) {
        HudElementRegistry.replaceElement(id, vanilla -> (context, counter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (active(client)) {
                painter.paint(context, client);
            } else {
                vanilla.render(context, counter);
            }
        });
    }

    /** Только в выживании и приключении: в творческом полосок нет и в обычной игре. */
    private static boolean active(MinecraftClient client) {
        return enabled && client.player != null && !client.player.isCreative() && !client.player.isSpectator();
    }

    private static void draw(DrawContext context, MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        long now = System.currentTimeMillis();
        float dt = AnimationEngine.delta();

        int width = context.getScaledWindowWidth(), height = context.getScaledWindowHeight();
        int left = width / 2 - 91, right = width / 2 + 5;

        // Здоровье. Цвет говорит об отраве, иссушении и заморозке.
        float max = Math.max(1f, player.getMaxHealth());
        float health = player.getHealth();
        int extra = (int) Math.ceil(player.getAbsorptionAmount());
        HEALTH.move(MathHelper.clamp(health / max, 0f, 1f), dt, now);
        int key = (int) Math.ceil(health) * 1000 + extra;
        if (key != HEALTH.key) {
            HEALTH.key = key;
            HEALTH.text = "❤ " + (int) Math.ceil(health) + (extra > 0 ? " +" + extra : "");
        }
        int colour = player.hasStatusEffect(StatusEffects.WITHER) ? 0xFF4A3A48
            : player.hasStatusEffect(StatusEffects.POISON) ? 0xFF7FA93A
            : player.isFrozen() ? 0xFF7FD4FF : 0xFFFF4D67;
        if (health > 0f && health / max < 0.25f) {
            // Мало здоровья: полоска мягко пульсирует.
            float pulse = 0.5f + 0.5f * (float) Math.sin(now % 100_000 / 130.0);
            Ui.round(context, left - 4, height - 46, WIDTH + 8, HEIGHT + 8, 7, (int) (30 + 80 * pulse) << 24 | 0xFF2040);
        }
        bar(context, client, HEALTH, left, height - 42, WIDTH, colour, extra > 0 ? 0xFFFFC845 : 0);

        // Броня — только когда надета.
        int armor = player.getArmor();
        if (armor > 0) {
            ARMOR.move(Math.min(1f, armor / 20f), dt, now);
            if (armor != ARMOR.key) {
                ARMOR.key = armor;
                ARMOR.text = "Броня " + armor + " · " + Math.min(100, armor * 5) + "%";
            }
            bar(context, client, ARMOR, left, height - 54, WIDTH, 0xFF8FB8E8, 0);
        }

        // Голод. Верхом на животном здесь ванильное здоровье скакуна.
        if (!(player.getVehicle() instanceof LivingEntity)) {
            int food = player.getHungerManager().getFoodLevel();
            FOOD.move(food / 20f, dt, now);
            if (food != FOOD.key) {
                FOOD.key = food;
                FOOD.text = "Еда " + food;
            }
            bar(context, client, FOOD, right, height - 42, WIDTH, 0xFFE09A3C, 0);
        }

        // Опыт.
        if (!player.hasVehicle()) {
            XP.move(MathHelper.clamp(player.experienceProgress, 0f, 1f), dt, now);
            if (player.experienceLevel != XP.key) {
                XP.key = player.experienceLevel;
                XP.text = Integer.toString(XP.key);
                XP.shown = player.experienceProgress; // новый уровень: полоска не ползёт назад
                XP.ghost = XP.shown;
            }
            int y = height - 29;
            Ui.round(context, left - 1, y - 1, 184, 7, 3, Ultra.enabled ? 0xFF10141E : 0x40FFFFFF);
            Ui.round(context, left, y, 182, 5, 2, 0xD010141E);
            int fill = Math.round(182 * XP.shown);
            if (fill > 0) {
                Ui.round(context, left, y, Math.max(4, fill), 5, 2, 0xFF8CE86A);
            }
            if (XP.key > 0) {
                int w = Txt.width(Fonts.get(), XP.text);
                Txt.draw(context, Fonts.of(context), XP.text, width / 2 - w / 2, y - 9, 0xFFB8FF8A);
            }
        }
    }

    private static void bar(DrawContext context, MinecraftClient client, Bar bar, int x, int y, int width,
            int colour, int rim) {
        if (Ultra.enabled) {
            Ui.round(context, x - 1, y - 1, width + 2, HEIGHT + 2, 4, rim != 0 ? rim | 0xFF000000 : 0xFF10141E);
            Ui.round(context, x, y, width, HEIGHT, 3, 0xFF10141E);
        } else {
            Ui.round(context, x - 2, y - 2, width + 4, HEIGHT + 4, 5, (rim != 0 ? rim & 0xFFFFFF : Theme.rgb()) | 0x38000000);
            Ui.round(context, x - 1, y - 1, width + 2, HEIGHT + 2, 4, rim != 0 ? rim & 0xD0FFFFFF : 0x50FFFFFF);
            Ui.round(context, x, y, width, HEIGHT, 3, 0xD810141E);
        }
        int ghost = Math.round(width * bar.ghost), fill = Math.round(width * bar.shown);
        if (ghost > fill) {
            Ui.round(context, x, y, Math.max(6, ghost), HEIGHT, 3, 0xD0FF9A9A);
        }
        if (fill > 0) {
            Ui.round(context, x, y, Math.max(6, fill), HEIGHT, 3, colour);
            if (!Ultra.enabled) {
                context.fill(x + 2, y + 1, x + Math.max(6, fill) - 2, y + 2, 0x50FFFFFF); // блик
            }
        }
        Txt.draw(context, Fonts.of(context), bar.text, x + 4, y + 1, 0xFFFFFFFF);
    }
}
