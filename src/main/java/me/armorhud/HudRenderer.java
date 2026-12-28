package me.armorhud;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Информация в левом верхнем углу: версия, FPS, здоровье, броня, координаты. */
public class HudRenderer {
    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET,
        EquipmentSlot.MAINHAND
    };

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        // Открытый F3 занимает углы экрана. Отдельные строки отладки HUD не прячут.
        if (client.player == null || client.options.hudHidden || client.debugHudEntryList.isF3Enabled()) {
            return;
        }

        begin(context, HudGroup.STATUS);
        drawStatus(context, client);
        context.getMatrices().popMatrix();

        begin(context, HudGroup.ARMOR);
        if (Config.armor) {
            drawArmor(context, client, 41);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.INFO);
        InfoPanel.draw(context, client, infoY(client));
        context.getMatrices().popMatrix();

        begin(context, HudGroup.EFFECTS);
        if (Extras.effects) {
            EffectsPanel.draw(context, client);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.KEYS);
        if (Features.keystrokes) {
            Keystrokes.draw(context, client);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.PLATE);
        if (Plate.enabled) {
            Plate.draw(context, client);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.SESSION);
        if (Session.enabled) {
            Session.draw(context, client);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.TARGET);
        if (TargetCard.enabled) {
            TargetCard.draw(context, client);
        }
        context.getMatrices().popMatrix();

        begin(context, HudGroup.COMPASS);
        if (Polish.compass) {
            Polish.drawCompass(context, client);
        }
        context.getMatrices().popMatrix();

        // Пока открыто меню, уведомления рисует оно само — поверх затемнения.
        if (!(client.currentScreen instanceof MenuScreen)) {
            Notifications.draw(context, client);
        }

        Music.drawHud(context);
        Polish.draw(context, client);
        HudExtras.draw(context, client);
        Cosmetics.drawHitmarker(context);

        if (Config.warnings) {
            Warnings.draw(context, client);
        }
    }

    private static void begin(DrawContext context, HudGroup group) {
        int[] anchor = anchor(group, context.getScaledWindowWidth(), context.getScaledWindowHeight());
        float scale = Style.scale / 100f;

        // Масштаб идёт от своего угла экрана, чтобы правые блоки не уезжали за край.
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(anchor[0] + group.dx, anchor[1] + group.dy);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-anchor[0], -anchor[1]);
    }

    private static int[] anchor(HudGroup group, int width, int height) {
        return switch (group) {
            case EFFECTS -> new int[] {width, 56};
            case KEYS -> new int[] {width, height};
            case PLATE, COMPASS -> new int[] {width / 2, 0};
            case SESSION -> new int[] {0, height / 2};
            case TARGET -> new int[] {width / 2, height / 2};
            default -> new int[] {0, 0};
        };
    }

    /** Информация начинается сразу под бронёй. */
    private static int infoY(MinecraftClient client) {
        int y = 41;
        if (Config.armor) {
            for (EquipmentSlot slot : SLOTS) {
                if (client.player.getEquippedStack(slot).isDamageable()) {
                    y += 23;
                }
            }
        }
        return y;
    }

    /** Рамка блока для редактора: x, y, ширина, высота. */
    public static int[] bounds(HudGroup group, MinecraftClient client, int screenWidth) {
        int[] box = switch (group) {
            case STATUS -> new int[] {4, 3, 112, 33};
            case ARMOR -> new int[] {4, 39, 92, Math.max(20, infoY(client) - 42)};
            case INFO -> new int[] {4, infoY(client) - 1, 130,
                Math.max(12, InfoPanel.lines(client).size() * 11 + 8)};
            case EFFECTS -> new int[] {screenWidth - 124, 56, 120, 46};
            case KEYS -> new int[] {screenWidth - 66, client.getWindow().getScaledHeight() - 86, 62, 82};
            case PLATE -> {
                int plate = Plate.width(client);
                yield new int[] {(screenWidth - plate) / 2, 2, plate, 16};
            }
            case SESSION -> new int[] {4, client.getWindow().getScaledHeight() / 2 + 20,
                Session.WIDTH, Session.HEIGHT};
            case TARGET -> new int[] {screenWidth / 2 + 24, client.getWindow().getScaledHeight() / 2 + 20,
                TargetCard.WIDTH, TargetCard.HEIGHT};
            case COMPASS -> new int[] {screenWidth / 2 - 84, Plate.enabled ? 22 : 4, 168, 18};
        };
        int[] anchor = anchor(group, screenWidth, client.getWindow().getScaledHeight());
        float scale = Style.scale / 100f;
        box[0] = Math.round(anchor[0] + (box[0] - anchor[0]) * scale) + group.dx;
        box[1] = Math.round(anchor[1] + (box[1] - anchor[1]) * scale) + group.dy;
        box[2] = Math.round(box[2] * scale);
        box[3] = Math.round(box[3] * scale);
        return box;
    }

    private static float shownHealth = 1f;

    /** Одна стеклянная карточка: название, версия, FPS и полоска здоровья. */
    private static void drawStatus(DrawContext context, MinecraftClient client) {
        boolean fps = Config.fps && !Plate.enabled;
        if (!Config.version && !fps && !Config.health) {
            return;
        }
        Ui.shadow(context, 4, 3, 112, 33, 9);
        Ui.panel(context, 4, 3, 112, 33, 9, Theme.rgb(), 0.15f);
        context.drawTextWithShadow(client.textRenderer, "Lumen", 10, 8, Style.text(Theme.soft()));
        if (fps) {
            String text = client.getCurrentFps() + " FPS";
            int w = client.textRenderer.getWidth(text);
            Ui.round(context, 107 - w, 6, w + 6, 12, 6, 0x40FFFFFF);
            context.drawTextWithShadow(client.textRenderer, text, 110 - w, 8, Style.text(0xFFFFFFFF));
        }
        if (Config.version) {
            String version = FabricLoader.getInstance().getModContainer("minecraft")
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(43f, 9f);
            context.getMatrices().scale(0.6f, 0.6f);
            context.drawTextWithShadow(client.textRenderer, version, 0, 2, Style.text(0xFFD8E4F4));
            context.getMatrices().popMatrix();
        }
        if (Config.health) {
            float max = Math.max(1f, client.player.getMaxHealth());
            float health = client.player.getHealth();
            shownHealth += (Math.min(1f, health / max) - shownHealth) * 0.12f;
            Identifier heart = Identifier.ofVanilla("hud/heart/full");
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, heart, 10, 22, 9, 9);
            Ui.round(context, 23, 24, 58, 5, 2, 0x60202834);
            Ui.round(context, 23, 24, Math.max(4, Math.round(58 * shownHealth)), 5, 2, 0xFFFF6B7A);
            int extra = (int) Math.ceil(client.player.getAbsorptionAmount());
            String text = (int) Math.ceil(health) + (extra > 0 ? "+" + extra : "");
            context.drawTextWithShadow(client.textRenderer, text, 86, 23, Style.text(0xFFFFFFFF));
        }
    }

    private static final float[] SHOWN = new float[SLOTS.length];
    private static long armorAt = System.nanoTime();

    /** Рисует прочность надетых вещей. */
    private static void drawArmor(DrawContext context, MinecraftClient client, int y) {
        long now = System.nanoTime();
        float k = Polish.ease((now - armorAt) / 1_000_000_000f, 8f);
        armorAt = now;
        for (int i = 0; i < SLOTS.length; i++) {
            EquipmentSlot slot = SLOTS[i];
            ItemStack stack = client.player.getEquippedStack(slot);
            if (stack.isEmpty() || !stack.isDamageable()) {
                continue;
            }

            int max = stack.getMaxDamage();
            int left = max - stack.getDamage();
            int color = durabilityColor(left * 100 / max);

            // Фон и цветная полоска слева.
            Ui.shadow(context, 4, y - 2, 92, 20, 3);
            Ui.panel(context, 4, y - 2, 92, 20, 7, Theme.rgb(), 0.1f);
            context.fill(4, y - 2, 6, y + 18, color);

            // Значок предмета и числа.
            context.drawItem(stack, 9, y);
            context.drawTextWithShadow(client.textRenderer, left + "/" + max, 30, y, color);

            // Шкала прочности.
            context.fill(30, y + 11, 90, y + 13, 0xFF333344);
            SHOWN[i] += ((float) left / max - SHOWN[i]) * k; // полоска доезжает плавно
            context.fill(30, y + 11, 30 + Math.round(60 * SHOWN[i]), y + 13, color);

            y += 23;
        }
    }

    /** Зелёный — больше половины, жёлтый — больше пятой части, иначе красный. */
    private static int durabilityColor(int percent) {
        if (percent > 50) {
            return 0xFF55FF88;
        }
        if (percent > 20) {
            return 0xFFFFCC33;
        }
        return 0xFFFF4466;
    }
}
