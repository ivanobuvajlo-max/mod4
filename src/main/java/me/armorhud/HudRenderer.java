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

        begin(context, HudGroup.WATERMARK);
        if (Watermark.enabled) {
            Watermark.draw(context, client);
        }
        context.getMatrices().popMatrix();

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
        int[] anchor;
        float scale = scale(group);
        // Крупный блок не должен уезжать за край экрана.
        int fixX = 0, fixY = 0;
        if (group.scale > 100) {
            int[] box = bounds(group, MinecraftClient.getInstance(), context.getScaledWindowWidth());
            fixX = box[0] - rawX;
            fixY = box[1] - rawY;
        }

        // Масштаб идёт от своего угла экрана, чтобы правые блоки не уезжали за край.
        context.getMatrices().pushMatrix();
        anchor = anchor(group, context.getScaledWindowWidth(), context.getScaledWindowHeight()); // bounds занял общий массив
        context.getMatrices().translate(anchor[0] + group.dx + fixX, anchor[1] + group.dy + shift(group) + fixY);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-anchor[0], -anchor[1]);
    }

    static float scale(HudGroup group) {
        return Style.scale / 100f * group.scale / 100f;
    }

    /** Левые блоки уступают место водяному знаку с учётом его размера. */
    private static int shift(HudGroup group) {
        return group == HudGroup.STATUS || group == HudGroup.ARMOR || group == HudGroup.INFO ? watermarkShift() : 0;
    }

    private static int watermarkShift() {
        return Watermark.enabled
            ? Watermark.offset() + Math.round((4 + Watermark.HEIGHT) * (scale(HudGroup.WATERMARK) - 1f)) : 0;
    }

    private static int[] anchor(HudGroup group, int width, int height) {
        // Один общий массив: значения нужны только до следующего вызова.
        ANCHOR[0] = switch (group) {
            case EFFECTS, KEYS -> width;
            case PLATE, COMPASS, TARGET -> width / 2;
            default -> 0;
        };
        ANCHOR[1] = switch (group) {
            case EFFECTS -> 56;
            case KEYS -> height;
            case SESSION, TARGET -> height / 2;
            default -> 0;
        };
        return ANCHOR;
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

    /** Рамка блока для редактора: x, y, ширина, высота. Массив общий — читать сразу. */
    static int[] bounds(HudGroup group, MinecraftClient client, int screenWidth) {
        int screenHeight = client.getWindow().getScaledHeight();
        int[] box = raw(group, client, screenWidth, screenHeight);
        rawX = box[0];
        rawY = box[1];
        // Зажимаем только увеличенные блоки: при 100% всё стоит как раньше.
        if (group != HudGroup.PLAYER && group.scale > 100) {
            box[0] = Math.max(0, Math.min(box[0], screenWidth - box[2]));
            box[1] = Math.max(0, Math.min(box[1], screenHeight - box[3]));
        }
        return box;
    }

    /** Место блока до зажатия в экран (после bounds): от него считается перетаскивание. */
    static int rawX, rawY;

    private static int[] raw(HudGroup group, MinecraftClient client, int screenWidth, int screenHeight) {
        if (group == HudGroup.BARS) {
            // Низ полосок остаётся над хотбаром при любом размере.
            float s = group.scale / 100f;
            return box(screenWidth / 2 - Math.round(93 * s) + group.dx,
                screenHeight - 22 - Math.round(34 * s) + group.dy, Math.round(186 * s), Math.round(34 * s));
        }
        if (group == HudGroup.PLAYER) {
            float size = Music.hudScale / 100f;
            return box((int) ((screenWidth - MiniPlayer.W * size) * MiniPlayer.x / 100f),
                (int) ((screenHeight - MiniPlayer.H * size) * MiniPlayer.y / 100f),
                Math.round(MiniPlayer.W * size), Math.round(MiniPlayer.H * size));
        }
        switch (group) {
            case WATERMARK -> box(4, 4, Watermark.width(client), Watermark.HEIGHT);
            case STATUS -> box(4, 3, 112, 33);
            case ARMOR -> box(4, 39, 92, Math.max(20, infoY(client) - 42));
            case INFO -> box(4, infoY(client) - 1, 130, Math.max(12, InfoPanel.lines(client).size() * 11 + 8));
            case EFFECTS -> box(screenWidth - 124, 56, 120, 46);
            case KEYS -> box(screenWidth - 66, screenHeight - 86, 62, 82);
            case PLATE -> {
                int plate = Plate.width(client);
                box((screenWidth - plate) / 2, Plate.top(client, plate), plate, 16);
            }
            case SESSION -> box(sessionLeft(client, screenHeight), screenHeight / 2 + 20, Session.WIDTH, Session.HEIGHT);
            case TARGET -> box(TargetCard.left(screenWidth), screenHeight / 2 + 20, TargetCard.WIDTH, TargetCard.HEIGHT);
            default -> box(screenWidth / 2 - 84, Polish.compassTop(client), 168, 18); // COMPASS
        }
        int[] anchor = anchor(group, screenWidth, screenHeight);
        float scale = scale(group);
        BOX[0] = Math.round(anchor[0] + (BOX[0] - anchor[0]) * scale) + group.dx;
        BOX[1] = Math.round(anchor[1] + (BOX[1] - anchor[1]) * scale) + group.dy + shift(group);
        BOX[2] = Math.round(BOX[2] * scale);
        BOX[3] = Math.round(BOX[3] * scale);
        return BOX;
    }

    private static final int[] BOX = new int[4];

    /** Статистика стоит слева; если там уже броня и строки, встаёт правее них. */
    static int sessionLeft(MinecraftClient client, int screenHeight) {
        int lines = InfoPanel.lines(client).size();
        int info = infoY(client);
        int bottom = lines > 0 ? info + lines * 11 + 6 : info - 3;
        if (bottom + watermarkShift() <= screenHeight / 2 + 16) {
            return 4;
        }
        return lines > 0 ? Math.max(100, InfoPanel.width() + 8) : 100;
    }

    private static int[] box(int x, int y, int w, int h) {
        BOX[0] = x;
        BOX[1] = y;
        BOX[2] = w;
        BOX[3] = h;
        return BOX;
    }

    private static final Identifier HEART = Identifier.ofVanilla("hud/heart/full");
    private static final int[] ANCHOR = new int[2];
    private static float shownHealth = 1f;
    private static int shownFps = -1, healthKey = -1;
    private static String fpsText = "", healthText = "", version;
    private static final long[] ARMOR_KEY = new long[SLOTS.length];
    private static final String[] ARMOR_TEXT = new String[SLOTS.length];

    /** Одна стеклянная карточка: название, версия, FPS и полоска здоровья. */
    private static void drawStatus(DrawContext context, MinecraftClient client) {
        boolean fps = Config.fps && !Plate.enabled && !Watermark.enabled;
        if (!Config.version && !fps && !Config.health) {
            return;
        }
        Ui.panel(context, 4, 3, 112, 33, 9, Theme.rgb(), 0.15f);
        Txt.draw(context, Fonts.of(context), "Lumen", 10, 8, Style.text(Theme.soft()));
        if (fps) {
            if (client.getCurrentFps() != shownFps) {
                shownFps = client.getCurrentFps();
                fpsText = shownFps + " FPS";
            }
            String text = fpsText;
            int w = Txt.width(Fonts.get(), text);
            Ui.round(context, 107 - w, 6, w + 6, 12, 6, 0x40FFFFFF);
            Txt.draw(context, Fonts.of(context), text, 110 - w, 8, Style.text(0xFFFFFFFF));
        }
        if (Config.version) {
            if (version == null) {
                version = FabricLoader.getInstance().getModContainer("minecraft")
                    .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("?");
            }
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(43f, 9f);
            context.getMatrices().scale(0.6f, 0.6f);
            Txt.draw(context, Fonts.of(context), version, 0, 2, Style.text(0xFFD8E4F4));
            context.getMatrices().popMatrix();
        }
        if (Config.health) {
            float max = Math.max(1f, client.player.getMaxHealth());
            float health = client.player.getHealth();
            shownHealth += (Math.min(1f, health / max) - shownHealth) * 0.12f;
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, HEART, 10, 22, 9, 9);
            Ui.round(context, 23, 24, 58, 5, 2, 0x60202834);
            Ui.round(context, 23, 24, Math.max(4, Math.round(58 * shownHealth)), 5, 2, 0xFFFF6B7A);
            int extra = (int) Math.ceil(client.player.getAbsorptionAmount());
            int key = (int) Math.ceil(health) * 1000 + extra;
            if (key != healthKey) {
                healthKey = key;
                healthText = (int) Math.ceil(health) + (extra > 0 ? "+" + extra : "");
            }
            String text = healthText;
            Txt.draw(context, Fonts.of(context), text, 86, 23, Style.text(0xFFFFFFFF));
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

            long durability = (long) left << 32 | max;
            if (ARMOR_TEXT[i] == null || ARMOR_KEY[i] != durability) {
                ARMOR_KEY[i] = durability;
                ARMOR_TEXT[i] = left + "/" + max;
            }

            // Фон и цветная полоска слева.
            Ui.panel(context, 4, y - 2, 92, 20, 7, Theme.rgb(), 0.1f);
            context.fill(4, y - 2, 6, y + 18, color);

            // Значок предмета и числа.
            context.drawItem(stack, 9, y);
            Txt.draw(context, Fonts.of(context), ARMOR_TEXT[i], 30, y, color);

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
