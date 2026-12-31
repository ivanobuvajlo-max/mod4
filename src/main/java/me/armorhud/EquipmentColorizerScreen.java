package me.armorhud;

import java.util.Locale;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Редактор расцветок экипировки в стиле Lumen Dark Glass.
 * Слева — категории и живое превью (предмет или 3D-манекен), справа — палитра, режим покраски и 12 пресетов.
 */
public class EquipmentColorizerScreen extends Screen {
    private static final String[] CAT_RU = {
        "Весь сет сразу", "Меч", "Кирка", "Топор", "Лопата", "Лук и Арбалет", "Броня и Элитры", "Тотем и Пёрлы"
    };
    private static final String[] CAT_EN = {
        "Whole Set", "Sword", "Pickaxe", "Axe", "Shovel", "Bow & Crossbow", "Armor & Elytra", "Totem & Pearls"
    };
    private static final int ALL = 0;

    private final boolean backToMenu;

    private final ItemStack[] samples = new ItemStack[EquipmentColorizer.COUNT];
    private final ItemStack[] diamondArmor = {
        new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
        new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS)
    };
    private final ItemStack[] netheriteArmor = {
        new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
        new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)
    };

    private int selected = ALL;
    private float hue = 190f, sat = 1f, val = 1f;
    private int drag; // 0 — нет, 1 — квадрат S/V, 2 — полоса Hue
    private boolean updatingHex;
    private boolean previewNetherite;
    private TextFieldWidget hexField;

    private ArmorStandEntity previewStand;
    private ClientWorld standWorld;
    private boolean standNetherite;

    // Геометрия окна (пересчитывается в layout()).
    private int winW, winH, winX, winY, backX, backY;
    private static final int BACK_W = 68, BACK_H = 20, HEADER_H = 36;
    private int contentX, contentY, contentW, contentH;
    private int leftW, rightX, rightW;
    private int catRowH;
    private int previewX, previewY, previewW, previewH;
    private int svX, svY, svSize, hueX, hueW;
    private int infoX, infoW;
    private int resetY, resetH;
    private int modeY, applyY, smartW, modeH;
    private int presetTitleY, gridY, tileW, tileH;
    private static final int GRID_COLS = 4, GRID_GAP = 6, MODE_H = 20;

    public EquipmentColorizerScreen(boolean backToMenu) {
        super(Text.literal("Equipment Colorizer"));
        this.backToMenu = backToMenu;
        samples[EquipmentColorizer.SWORD] = new ItemStack(Items.DIAMOND_SWORD);
        samples[EquipmentColorizer.PICKAXE] = new ItemStack(Items.DIAMOND_PICKAXE);
        samples[EquipmentColorizer.AXE] = new ItemStack(Items.DIAMOND_AXE);
        samples[EquipmentColorizer.SHOVEL] = new ItemStack(Items.DIAMOND_SHOVEL);
        samples[EquipmentColorizer.BOW] = new ItemStack(Items.BOW);
        samples[EquipmentColorizer.ARMOR] = new ItemStack(Items.DIAMOND_CHESTPLATE);
        samples[EquipmentColorizer.TOTEM] = new ItemStack(Items.TOTEM_OF_UNDYING);
    }

    private static String t(String ru, String en) {
        return Lang.russian ? ru : en;
    }

    private String categoryName(int index) {
        return Lang.russian ? CAT_RU[index] : CAT_EN[index];
    }

    private int targetCat() {
        return selected == ALL ? 0 : selected - 1;
    }

    private boolean anyArmorEnabled() {
        return EquipmentColorizer.enabled[EquipmentColorizer.ARMOR];
    }

    private int firstEnabledNonArmor() {
        for (int c = 0; c < EquipmentColorizer.COUNT; c++) {
            if (c != EquipmentColorizer.ARMOR && EquipmentColorizer.enabled[c]) {
                return c;
            }
        }
        return -1;
    }

    private boolean previewsArmor() {
        return selected == 1 + EquipmentColorizer.ARMOR || selected == ALL && anyArmorEnabled();
    }

    /** Категория для крупной иконки предмета; -1 — только манекен. */
    private int previewItemCat() {
        if (selected == ALL) {
            int c = firstEnabledNonArmor();
            if (c >= 0) {
                return c;
            }
            return anyArmorEnabled() ? -1 : EquipmentColorizer.SWORD;
        }
        int c = selected - 1;
        return c == EquipmentColorizer.ARMOR ? -1 : c;
    }

    private ItemStack[] armorPreviewTarget() {
        return previewNetherite ? netheriteArmor : diamondArmor;
    }

    @Override
    protected void init() {
        layout();
        hexField = new TextFieldWidget(Fonts.get(), 0, 0, 80, 16, Text.literal("HEX"));
        hexField.setMaxLength(7);
        hexField.setDrawsBackground(false);
        hexField.setTextShadow(false);
        hexField.setEditableColor(0xFFFFFFFF);
        hexField.setPlaceholder(Text.literal("#RRGGBB"));
        hexField.setChangedListener(this::onHexChanged);
        addDrawableChild(hexField);
        layout();
        syncPaletteFromState();
    }

    private void layout() {
        winW = Math.min(760, Math.max(300, width - 12));
        winH = Math.min(470, Math.max(220, height - 12));
        winX = (width - winW) / 2;
        winY = (height - winH) / 2;
        backX = winX + winW - BACK_W - 14;
        backY = winY + 9;

        contentX = winX + 14;
        contentY = winY + HEADER_H;
        contentW = winW - 28;
        contentH = winH - HEADER_H - 12;

        int gap = contentW < 430 ? 8 : 12;
        leftW = contentW < 430 ? Math.max(112, contentW / 3) : Math.max(170, Math.min(236, (int) (contentW * 0.32f)));
        rightX = contentX + leftW + gap;
        rightW = contentX + contentW - rightX;
        if (rightW < 200) {
            leftW = Math.max(108, leftW - (200 - rightW));
            rightX = contentX + leftW + gap;
            rightW = contentX + contentW - rightX;
        }

        catRowH = Math.max(14, Math.min(22, (contentH / 2) / 8));
        previewX = contentX;
        previewY = contentY + catRowH * 8 + 8;
        previewW = leftW;
        previewH = Math.max(30, contentY + contentH - previewY);

        // Правая колонка: палитра, режим, «Применить ко всем», 12 пресетов.
        int fixed = 8 + MODE_H + 3 + 20 + 8 + 11 + 4;
        int minGrid = 3 * 16 + 12;
        int availSv = contentH - fixed - minGrid - 8;
        svSize = Math.max(48, Math.min(160, Math.min(availSv, rightW - 22 - 84)));
        svX = rightX;
        svY = contentY;
        hueX = svX + svSize + 8;
        hueW = 16;
        infoX = hueX + hueW + 10;
        infoW = Math.max(64, rightX + rightW - infoX);

        resetY = svY + 21;
        resetH = 17;
        modeY = svY + svSize + 8;
        applyY = modeY + MODE_H + 3;
        smartW = (rightW - 6) / 2;
        presetTitleY = applyY + 20 + 8;
        gridY = presetTitleY + 11 + 4;
        int gridH = Math.max(36, contentY + contentH - gridY);
        tileH = Math.max(12, Math.min(26, (gridH - GRID_GAP * 2) / 3));
        tileW = Math.max(36, (rightW - GRID_GAP * (GRID_COLS - 1)) / GRID_COLS);

        if (hexField != null) {
            hexField.setX(infoX + 4);
            hexField.setY(svY + 1);
            hexField.setWidth(Math.max(20, infoW - 8));
            hexField.setHeight(16);
        }
    }

    private void syncPaletteFromState() {
        int rgb = EquipmentColorizer.color[targetCat()] & 0xFFFFFF;
        float[] hsv = new float[3];
        EquipmentColorizer.rgbToHsv(rgb, hsv);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        syncHexField();
    }

    private void syncHexField() {
        if (hexField == null) {
            return;
        }
        updatingHex = true;
        String hex = String.format(Locale.ROOT, "%06X", EquipmentColorizer.color[targetCat()] & 0xFFFFFF);
        if (!hex.equals(hexField.getText())) {
            hexField.setText(hex);
        }
        updatingHex = false;
    }

    private void setTargetRgb(int rgb) {
        rgb &= 0xFFFFFF;
        if (selected == ALL) {
            for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
                EquipmentColorizer.color[i] = rgb;
                EquipmentColorizer.rainbow[i] = false;
                EquipmentColorizer.enabled[i] = true;
            }
        } else {
            int c = selected - 1;
            EquipmentColorizer.color[c] = rgb;
            EquipmentColorizer.rainbow[c] = false;
            EquipmentColorizer.enabled[c] = true;
        }
    }

    private void applyHsv() {
        setTargetRgb(EquipmentColorizer.hsvToRgb(hue, sat, val));
        syncHexField();
    }

    private void onHexChanged(String value) {
        if (updatingHex) {
            return;
        }
        String clean = value.trim();
        if (clean.startsWith("#")) {
            clean = clean.substring(1);
        }
        if (clean.length() != 6) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            if (Character.digit(clean.charAt(i), 16) < 0) {
                return;
            }
        }
        int rgb = Integer.parseInt(clean, 16) & 0xFFFFFF;
        setTargetRgb(rgb);
        float[] hsv = new float[3];
        EquipmentColorizer.rgbToHsv(rgb, hsv);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        Config.save();
    }

    private boolean presetActive(int preset) {
        if (selected == ALL) {
            for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
                if (!categoryMatchesPreset(i, preset)) {
                    return false;
                }
            }
            return true;
        }
        return categoryMatchesPreset(selected - 1, preset);
    }

    private static boolean categoryMatchesPreset(int cat, int preset) {
        if (!EquipmentColorizer.enabled[cat]) {
            return false;
        }
        if (preset == EquipmentColorizer.RAINBOW_PRESET) {
            return EquipmentColorizer.rainbow[cat];
        }
        return !EquipmentColorizer.rainbow[cat]
                && (EquipmentColorizer.color[cat] & 0xFFFFFF) == (EquipmentColorizer.PRESET_COLORS[preset] & 0xFFFFFF);
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        Ui.ensureBlur();
        if (client == null || client.world == null) {
            c.fillGradient(0, 0, width, height, 0xFF9DB2C9, 0xFF53667E);
            if (!Ultra.enabled) {
                applyBlur(c);
            }
            return;
        }
        if (MenuScreen.blur && !Ultra.enabled) {
            applyBlur(c);
        }
        c.fill(0, 0, width, height, 0x44000010);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        layout();
        long now = System.currentTimeMillis();
        MenuStyle.window(c, winX, winY, winW, winH, mouseX, mouseY);
        // Переливающаяся полоска сверху, как в меню Lumen.
        int span = winW - 28;
        for (int i = 0; i < span; i += 8) {
            float light = (float) (0.5 + 0.5 * Math.sin(i / 28.0 - now / 450.0));
            c.fill(winX + 14 + i, winY + 1, winX + 14 + Math.min(i + 8, span), winY + 3,
                ((int) (60 + 195 * light) & 255) << 24 | Theme.rgb());
        }

        // Заголовок и кнопка «Назад».
        MenuPaint.Label title = MenuPaint.label(c, t("Редактор расцветок", "Equipment Colorizer"), winW - 160, 1.15f);
        title.draw(c, winX + 18, winY + 8, 0xFFFFFFFF);
        MenuPaint.small(c, t("Экипировка и броня", "Equipment & Armor"), winX + 19, winY + 21, 0.62f, 0x99FFFFFF);
        boolean backHover = MenuScreen.inside(mouseX, mouseY, backX, backY, BACK_W, BACK_H);
        pill(c, backX, backY, BACK_W, BACK_H, t("Назад", "Back"), backHover, false, 0.7f);

        drawCategories(c, mouseX, mouseY);
        drawPreview(c, mouseX, mouseY);
        drawPalette(c, mouseX, mouseY);
        drawControls(c, mouseX, mouseY);
        drawPresets(c, mouseX, mouseY);

        // Поле HEX рисуется последним, чтобы текст был поверх своей плашки.
        super.render(c, mouseX, mouseY, delta);
    }

    private void pill(DrawContext c, int x, int y, int w, int h, String text, boolean hover, boolean active,
            float scale) {
        if (active) {
            Ui.glass(c, x, y, w, h, 8, Theme.rgb(), 0.8f);
        } else if (hover) {
            Ui.glass(c, x, y, w, h, 8, 0xFFFFFF, 0.28f);
        } else {
            Ui.round(c, x, y, w, h, 8, 0x16FFFFFF);
        }
        MenuPaint.Label label = MenuPaint.label(c, text, Math.max(8, w - 10), scale);
        label.draw(c, x + (w - label.width()) / 2f, y + (h - 7) / 2f,
                active || hover ? 0xFFFFFFFF : 0xFFDCE2F0);
    }

    private void drawCategories(DrawContext c, int mouseX, int mouseY) {
        for (int i = 0; i < 8; i++) {
            int y = contentY + i * catRowH;
            int h = catRowH - 2;
            boolean hover = MenuScreen.inside(mouseX, mouseY, contentX, y, leftW, h);
            boolean active = i == selected;
            if (active) {
                Ui.glass(c, contentX, y, leftW, h, 7, Theme.rgb(), 0.78f);
            } else if (hover) {
                Ui.glass(c, contentX, y, leftW, h, 7, 0xFFFFFF, 0.22f);
            } else {
                Ui.round(c, contentX, y, leftW, h, 7, 0x12FFFFFF);
            }
            int dotX = contentX + 7;
            int dotY = y + (h - 9) / 2;
            if (i == ALL) {
                drawRainbowDot(c, dotX, dotY, 9, 0xFF000000 | Theme.rgb(), true);
            } else {
                int cat = i - 1;
                int rgb = EquipmentColorizer.rainbow[cat] ? EquipmentColorizer.effectiveRgb(cat)
                        : EquipmentColorizer.color[cat] & 0xFFFFFF;
                int alpha = EquipmentColorizer.enabled[cat] ? 0xFF : 0x66;
                if (EquipmentColorizer.rainbow[cat] && EquipmentColorizer.enabled[cat]) {
                    drawRainbowDot(c, dotX, dotY, 9, 0xFF000000 | rgb, false);
                } else {
                    Ui.round(c, dotX, dotY, 9, 9, 4, alpha << 24 | rgb);
                }
            }
            MenuPaint.Label label = MenuPaint.label(c, categoryName(i), leftW - 32, 0.7f);
            label.draw(c, contentX + 21, y + (h - 7) / 2f, active ? 0xFFFFFFFF : 0xFFD6DBE8);
        }
    }

    private void drawRainbowDot(DrawContext c, int x, int y, int size, int ignored, boolean fixed) {
        int shift = (int) ((System.currentTimeMillis() / 24L) % 360L);
        int bands = Math.max(2, size / 2);
        for (int b = 0; b < bands; b++) {
            int rgb = EquipmentColorizer.hsvToRgb(shift + b * (360f / bands), 0.82f, 1f);
            int bx = x + b * size / bands;
            int bw = (b + 1) * size / bands - b * size / bands;
            c.fill(bx, y, bx + bw, y + size, 0xFF000000 | rgb);
        }
    }

    private void drawPreview(DrawContext c, int mouseX, int mouseY) {
        Ui.round(c, previewX - 1, previewY - 1, previewW + 2, previewH + 2, 11, 0x26FFFFFF);
        Ui.round(c, previewX, previewY, previewW, previewH, 10, 0xB207090E);
        // Лёгкая сетка, чтобы превью читалось как стеклянная витрина.
        c.enableScissor(previewX + 1, previewY + 1, previewX + previewW - 1, previewY + previewH - 1);
        for (int gx = previewX + 12; gx < previewX + previewW; gx += 14) {
            c.fill(gx, previewY, gx + 1, previewY + previewH, 0x08FFFFFF);
        }
        for (int gy = previewY + 12; gy < previewY + previewH; gy += 14) {
            c.fill(previewX, gy, previewX + previewW, gy + 1, 0x08FFFFFF);
        }
        c.disableScissor();

        boolean armor = previewsArmor();
        int itemCat = previewItemCat();
        double localX = mouseX, localY = mouseY;
        if (armor) {
            int areaX1 = previewX + 4;
            int areaX2 = previewX + previewW - 4;
            if (itemCat >= 0) {
                areaX1 = previewX + previewW / 2 - 2;
            }
            drawArmor(c, areaX1, previewY + 6, areaX2, previewY + previewH - 4, mouseX, mouseY);
            // Переключатель материала брони.
            int tw = 72, th = 16;
            int tx = previewX + previewW - tw - 6, ty = previewY + 6;
            boolean hover = MenuScreen.inside(mouseX, mouseY, tx, ty, tw, th);
            if (hover) {
                Ui.glass(c, tx, ty, tw, th, 7, 0xFFFFFF, 0.3f);
            } else {
                Ui.round(c, tx, ty, tw, th, 7, 0x66000000);
            }
            String mat = previewNetherite ? t("Нетерит", "Netherite") : t("Алмаз", "Diamond");
            MenuPaint.Label ml = MenuPaint.label(c, mat, tw - 8, 0.62f);
            ml.draw(c, tx + (tw - ml.width()) / 2f, ty + (th - 7) / 2f, 0xFFFFFFFF);
        }
        if (itemCat >= 0) {
            int x1 = previewX + 4;
            int x2 = previewX + previewW - 4;
            if (armor) {
                x2 = previewX + previewW / 2 - 2;
            }
            drawItemPreview(c, itemCat, x1, previewY + 6, x2, previewY + previewH - 4);
        }
        if (!armor && itemCat < 0) {
            // На главном меню без мира 3D-модель недоступна — показываем хотя бы нагрудник.
            drawItemPreview(c, EquipmentColorizer.ARMOR, previewX + 4, previewY + 6,
                    previewX + previewW - 4, previewY + previewH - 4);
        }
        if (EquipmentColorizer.rainbow[selected == ALL ? 0 : selected - 1]) {
            MenuPaint.small(c, t("Радужный перелив", "Rainbow flow"), previewX + 8, previewY + previewH - 13,
                    0.58f, 0xCCFFFFFF);
        }
    }

    private void drawItemPreview(DrawContext c, int cat, int x1, int y1, int x2, int y2) {
        float cx = (x1 + x2) / 2f, cy = (y1 + y2) / 2f;
        float avail = Math.min(x2 - x1, y2 - y1);
        if (cat == EquipmentColorizer.TOTEM) {
            float size = Math.max(14f, Math.min(64f, avail * 0.42f));
            drawBigItem(c, samples[EquipmentColorizer.TOTEM], cx - size * 0.45f, cy, size);
            drawBigItem(c, new ItemStack(Items.ENDER_PEARL), cx + size * 0.48f, cy + size * 0.25f, size * 0.8f);
        } else {
            float size = Math.max(16f, Math.min(108f, avail * 0.68f));
            float limitW = (x2 - x1) * 0.82f;
            size = Math.min(size, limitW);
            drawBigItem(c, samples[cat], cx, cy, size);
        }
    }

    private void drawBigItem(DrawContext c, ItemStack stack, float cx, float cy, float sizePx) {
        float scale = Math.max(1f, sizePx / 16f);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(cx, cy);
        c.getMatrices().scale(scale, scale);
        c.drawItem(stack, -8, -8);
        c.getMatrices().popMatrix();
    }

    private void drawArmor(DrawContext c, int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
        if (client == null || client.world == null) {
            return;
        }
        if (previewStand == null || standWorld != client.world) {
            standWorld = client.world;
            previewStand = new ArmorStandEntity(client.world, 0, 0, 0);
            previewStand.setShowArms(true);
            previewStand.setNoGravity(true);
            standNetherite = !previewNetherite;
        }
        if (standNetherite != previewNetherite) {
            standNetherite = previewNetherite;
            ItemStack[] set = armorPreviewTarget();
            previewStand.equipStack(EquipmentSlot.HEAD, set[0]);
            previewStand.equipStack(EquipmentSlot.CHEST, set[1]);
            previewStand.equipStack(EquipmentSlot.LEGS, set[2]);
            previewStand.equipStack(EquipmentSlot.FEET, set[3]);
        }
        int size = Math.max(14, (int) ((y2 - y1) / 1.95f));
        InventoryScreen.drawEntity(c, x1, y1, x2, y2, size, 0.0625f, mouseX, mouseY, previewStand);
    }

    private void drawPalette(DrawContext c, int mouseX, int mouseY) {
        // Квадрат насыщенности и яркости (слева белый, снизу чёрный).
        int hueRgb = EquipmentColorizer.hsvToRgb(hue, 1f, 1f) & 0xFFFFFF;
        c.fill(svX, svY, svX + svSize, svY + svSize, 0xFF000000 | hueRgb);
        int strips = 32;
        for (int i = 0; i < strips; i++) {
            int x0 = svX + i * svSize / strips;
            int x1 = svX + (i + 1) * svSize / strips;
            float f = 1f - (i + 0.5f) / strips;
            int alpha = (int) (Math.max(0f, Math.min(1f, f)) * 255f);
            c.fill(x0, svY, x1, svY + svSize, alpha << 24 | 0xFFFFFF);
        }
        c.fillGradient(svX, svY, svX + svSize, svY + svSize, 0x00000000, 0xFF000000);
        // Рамка и маркер выбранного цвета.
        c.fill(svX - 1, svY - 1, svX + svSize + 1, svY, 0x40FFFFFF);
        c.fill(svX - 1, svY + svSize, svX + svSize + 1, svY + svSize + 1, 0x40FFFFFF);
        c.fill(svX - 1, svY, svX, svY + svSize, 0x40FFFFFF);
        c.fill(svX + svSize, svY, svX + svSize + 1, svY + svSize, 0x40FFFFFF);
        int markerX = svX + (int) (sat * (svSize - 1));
        int markerY = svY + (int) ((1f - val) * (svSize - 1));
        Ui.round(c, markerX - 3, markerY - 3, 7, 7, 4, 0xFF000000);
        Ui.round(c, markerX - 2, markerY - 2, 5, 5, 3, 0xFFFFFFFF);

        // Полоса Hue.
        int hueBands = 36;
        for (int i = 0; i < hueBands; i++) {
            int y0 = svY + i * svSize / hueBands;
            int y1 = svY + (i + 1) * svSize / hueBands;
            int rgb = EquipmentColorizer.hsvToRgb((i + 0.5f) * 360f / hueBands, 1f, 1f);
            c.fill(hueX, y0, hueX + hueW, y1, 0xFF000000 | rgb);
        }
        int hy = svY + (int) (hue / 360f * (svSize - 1));
        c.fill(hueX - 2, hy - 1, hueX + hueW + 2, hy, 0xFFFFFFFF);
        c.fill(hueX - 2, hy + 1, hueX + hueW + 2, hy + 2, 0xFF000000);
        if (drag == 1) {
            Ui.round(c, markerX - 4, markerY - 4, 9, 9, 5, 0x55000000);
        }

        // Поле HEX с собственной плашкой (сам виджет рисует super.render).
        Ui.round(c, infoX, svY, infoW, 18, 8, 0x33000000);
        c.fill(infoX + 7, svY + 17, infoX + infoW - 7, svY + 18, 0x30FFFFFF);
        boolean resetHover = MenuScreen.inside(mouseX, mouseY, infoX, resetY, infoW, resetH);
        pill(c, infoX, resetY, infoW, resetH, t("Сбросить", "Reset"), resetHover, false, 0.68f);

        int swatchY = resetY + resetH + 4;
        int swatchH = svY + svSize - swatchY;
        if (swatchH >= 10) {
            boolean rainbowActive = EquipmentColorizer.rainbow[targetCat()];
            Ui.round(c, infoX, swatchY, infoW, swatchH, 8, 0x33000000);
            if (rainbowActive) {
                int bands = 6;
                int shift = (int) ((System.currentTimeMillis() / 40L) % 360L);
                for (int b = 0; b < bands; b++) {
                    int bx0 = infoX + b * infoW / bands;
                    int bx1 = infoX + (b + 1) * infoW / bands;
                    int rgb = EquipmentColorizer.hsvToRgb(shift + b * 360f / bands, 0.8f, 1f);
                    c.fill(bx0, swatchY, bx1, swatchY + swatchH, 0xFF000000 | rgb);
                }
            } else {
                int shown = EquipmentColorizer.color[targetCat()] & 0xFFFFFF;
                Ui.round(c, infoX, swatchY, infoW, swatchH, 8, 0xFF000000 | shown);
            }
            c.fill(infoX + 6, swatchY + 2, infoX + infoW - 6, swatchY + 3, 0x55FFFFFF);
            if (EquipmentColorizer.rainbow[targetCat()]) {
                String rb = t("Радуга", "Rainbow");
                MenuPaint.Label rl = MenuPaint.label(c, rb, infoW - 8, 0.62f);
                rl.draw(c, infoX + (infoW - rl.width()) / 2f, swatchY + (swatchH - 7) / 2f, 0xFFFFFFFF);
            }
        }
    }

    private void drawControls(DrawContext c, int mouseX, int mouseY) {
        boolean isSmart = selected == ALL ? allSmart() : EquipmentColorizer.smart[selected - 1];
        boolean smartHover = MenuScreen.inside(mouseX, mouseY, rightX, modeY, smartW, MODE_H);
        boolean wholeHover = MenuScreen.inside(mouseX, mouseY, rightX + smartW + 6, modeY,
                rightW - smartW - 6, MODE_H);
        pill(c, rightX, modeY, smartW, MODE_H, t("Только рабочая часть / Пластины", "Working part / Plates"),
                smartHover, isSmart, 0.62f);
        pill(c, rightX + smartW + 6, modeY, rightW - smartW - 6, MODE_H,
                t("Весь предмет целиком", "Whole item"), wholeHover, !isSmart, 0.62f);
        boolean applyHover = MenuScreen.inside(mouseX, mouseY, rightX, applyY, rightW, 20);
        pill(c, rightX, applyY, rightW, 20, t("Применить ко всем", "Apply to all"), applyHover, false, 0.7f);
    }

    private boolean allSmart() {
        for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
            if (!EquipmentColorizer.smart[i]) {
                return false;
            }
        }
        return true;
    }

    private void drawPresets(DrawContext c, int mouseX, int mouseY) {
        MenuPaint.small(c, t("Готовые палитры", "Ready palettes"), rightX + 1, presetTitleY, 0.68f, 0xCCFFFFFF);
        int now = (int) ((System.currentTimeMillis() / 40L) % 360L);
        for (int p = 0; p < EquipmentColorizer.PRESET_NAMES.length; p++) {
            int col = p % GRID_COLS, row = p / GRID_COLS;
            int tx = rightX + col * (tileW + GRID_GAP);
            int ty = gridY + row * (tileH + GRID_GAP);
            boolean hover = MenuScreen.inside(mouseX, mouseY, tx, ty, tileW, tileH);
            boolean active = presetActive(p);
            if (active) {
                Ui.glass(c, tx, ty, tileW, tileH, 8, Theme.rgb(), 0.75f);
            } else if (hover) {
                Ui.glass(c, tx, ty, tileW, tileH, 8, 0xFFFFFF, 0.26f);
            } else {
                Ui.round(c, tx, ty, tileW, tileH, 8, 0x14FFFFFF);
            }
            int sw = 11;
            int sx = tx + 5;
            int sy = ty + (tileH - sw) / 2;
            if (p == EquipmentColorizer.RAINBOW_PRESET) {
                for (int b = 0; b < 4; b++) {
                    int rgb = EquipmentColorizer.hsvToRgb(now + b * 90f, 0.82f, 1f);
                    int bx = sx + b * sw / 4;
                    c.fill(bx, sy, bx + sw / 4, sy + sw, 0xFF000000 | rgb);
                }
            } else {
                int rgb = EquipmentColorizer.PRESET_COLORS[p] & 0xFFFFFF;
                Ui.round(c, sx, sy, sw, sw, 5, 0xFF000000 | rgb);
                c.fill(sx + 2, sy + 1, sx + sw - 2, sy + 2, 0x66FFFFFF);
            }
            MenuPaint.Label label = MenuPaint.label(c, EquipmentColorizer.PRESET_NAMES[p], tileW - 24, 0.64f);
            label.draw(c, tx + 20, ty + (tileH - 7) / 2f, active || hover ? 0xFFFFFFFF : 0xFFD4D9E6);
        }
    }

    private boolean inPreset(double mx, double my, int p) {
        int col = p % GRID_COLS, row = p / GRID_COLS;
        int tx = rightX + col * (tileW + GRID_GAP);
        int ty = gridY + row * (tileH + GRID_GAP);
        return MenuScreen.inside(mx, my, tx, ty, tileW, tileH);
    }

    private void updateSv(double mx, double my) {
        sat = (float) Math.max(0, Math.min(1, (mx - svX) / Math.max(1, svSize - 1)));
        val = (float) Math.max(0, Math.min(1, 1 - (my - svY) / Math.max(1, svSize - 1)));
        applyHsv();
    }

    private void updateHue(double my) {
        hue = (float) Math.max(0, Math.min(1, (my - svY) / Math.max(1, svSize - 1))) * 360f;
        if (hue >= 360f) {
            hue = 359.9f;
        }
        applyHsv();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        double mx = click.x(), my = click.y();
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }
        boolean onHex = MenuScreen.inside(mx, my, infoX, svY, infoW, 18);
        if (!onHex && hexField != null && hexField.isFocused()) {
            hexField.setFocused(false);
        }
        if (MenuScreen.inside(mx, my, backX, backY, BACK_W, BACK_H)) {
            UiSounds.click();
            close();
            return true;
        }
        for (int i = 0; i < 8; i++) {
            int y = contentY + i * catRowH;
            if (MenuScreen.inside(mx, my, contentX, y, leftW, catRowH - 2)) {
                selected = i;
                drag = 0;
                syncPaletteFromState();
                UiSounds.click();
                return true;
            }
        }
        if (previewsArmor() && MenuScreen.inside(mx, my, previewX + previewW - 78, previewY + 6, 72, 16)) {
            previewNetherite = !previewNetherite;
            UiSounds.click();
            return true;
        }
        if (MenuScreen.inside(mx, my, svX, svY, svSize, svSize)) {
            drag = 1;
            updateSv(mx, my);
            UiSounds.click();
            return true;
        }
        if (MenuScreen.inside(mx, my, hueX, svY, hueW, svSize)) {
            drag = 2;
            updateHue(my);
            UiSounds.click();
            return true;
        }
        if (MenuScreen.inside(mx, my, infoX, resetY, infoW, resetH)) {
            if (selected == ALL) {
                for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
                    EquipmentColorizer.enabled[i] = false;
                    EquipmentColorizer.rainbow[i] = false;
                }
            } else {
                int c = selected - 1;
                EquipmentColorizer.enabled[c] = false;
                EquipmentColorizer.rainbow[c] = false;
            }
            Config.save();
            UiSounds.click();
            return true;
        }
        if (MenuScreen.inside(mx, my, rightX, modeY, smartW, MODE_H)) {
            setSmart(true);
            return true;
        }
        if (MenuScreen.inside(mx, my, rightX + smartW + 6, modeY, rightW - smartW - 6, MODE_H)) {
            setSmart(false);
            return true;
        }
        if (MenuScreen.inside(mx, my, rightX, applyY, rightW, 20)) {
            applyAllFromCurrent();
            return true;
        }
        for (int p = 0; p < EquipmentColorizer.PRESET_NAMES.length; p++) {
            if (inPreset(mx, my, p)) {
                int target = selected == ALL ? -1 : selected - 1;
                EquipmentColorizer.applyPreset(target, p);
                if (p == EquipmentColorizer.RAINBOW_PRESET) {
                    EquipmentColorizer.quickPreset = p;
                }
                syncPaletteFromState();
                Config.save();
                UiSounds.click();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private void setSmart(boolean value) {
        if (selected == ALL) {
            for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
                EquipmentColorizer.smart[i] = value;
            }
        } else {
            EquipmentColorizer.smart[selected - 1] = value;
        }
        Config.save();
        UiSounds.click();
    }

    private void applyAllFromCurrent() {
        int src = targetCat();
        int col = EquipmentColorizer.color[src];
        boolean sm = EquipmentColorizer.smart[src];
        boolean rb = EquipmentColorizer.rainbow[src];
        for (int i = 0; i < EquipmentColorizer.COUNT; i++) {
            EquipmentColorizer.color[i] = col;
            EquipmentColorizer.smart[i] = sm;
            EquipmentColorizer.rainbow[i] = rb;
            EquipmentColorizer.enabled[i] = true;
        }
        Config.save();
        UiSounds.click();
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (click.button() == 0) {
            if (drag == 1) {
                updateSv(click.x(), click.y());
                return true;
            }
            if (drag == 2) {
                updateHue(click.y());
                return true;
            }
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (drag != 0) {
            drag = 0;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            if (hexField != null && hexField.isFocused()) {
                hexField.setFocused(false);
            } else {
                close();
            }
            return true;
        }
        if ((input.key() == GLFW.GLFW_KEY_ENTER || input.key() == GLFW.GLFW_KEY_KP_ENTER)
                && hexField != null && hexField.isFocused()) {
            onHexChanged(hexField.getText());
            Config.save();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void close() {
        Config.save();
        UiSounds.close();
        if (backToMenu && client != null) {
            client.setScreen(new MenuScreen());
        } else {
            super.close();
        }
    }

    @Override
    public void removed() {
        Config.save();
        super.removed();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
