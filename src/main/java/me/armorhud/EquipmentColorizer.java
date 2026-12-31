package me.armorhud;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.Vector2f;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import me.armorhud.mixin.ItemRenderStateAccessor;
import me.armorhud.mixin.LayerRenderStateAccessor;

/**
 * Живая перекраска экипировки: мечи, инструменты, луки, броня, элитры, тотем и жемчуг Края.
 * Текстуры перекрашиваются по пикселям в отдельные динамические текстуры и подменяются
 * в ItemRenderState и EquipmentRenderer, поэтому в игре всё меняется сразу, без перезагрузки ресурсов.
 */
public final class EquipmentColorizer {
    public static final int SWORD = 0;
    public static final int PICKAXE = 1;
    public static final int AXE = 2;
    public static final int SHOVEL = 3;
    public static final int BOW = 4;
    public static final int ARMOR = 5;
    public static final int TOTEM = 6;
    public static final int COUNT = 7;

    public static final String[] PRESET_NAMES = {
        "Ледяной неон", "Аметист", "Рубин", "Изумруд", "Золотой закат", "Белый призрак",
        "Киберпанк", "Радужный перелив", "Неоновая бирюза", "Кровавая сталь", "Сакура", "Космос"
    };
    /** -1 — радужный перелив, остальные — RGB. */
    public static final int[] PRESET_COLORS = {
        0x5FE8FF, 0xA45CFF, 0xFF2E55, 0x22E07A, 0xFFB347, 0xF2F6FF,
        0xFF2BD6, -1, 0x19F5D0, 0xC41E3A, 0xFF8FC7, 0x6C63FF
    };
    public static final int RAINBOW_PRESET = 7;

    public static final boolean[] enabled = new boolean[COUNT];
    public static final int[] color = {0x5FE8FF, 0xA45CFF, 0xFF2E55, 0x22E07A, 0xFFB347, 0x5FE8FF, 0xFF2BD6};
    public static final boolean[] smart = {true, true, true, true, true, true, true};
    public static final boolean[] rainbow = new boolean[COUNT];
    public static int quickPreset;

    private EquipmentColorizer() {
    }

    public static String presetName() {
        return PRESET_NAMES[Math.max(0, Math.min(PRESET_NAMES.length - 1, quickPreset))];
    }

    /** Быстрый выбор пресета из карточки меню: применяется ко всему сету. */
    public static void cycleQuickPreset(int direction) {
        quickPreset = Math.floorMod(quickPreset + direction, PRESET_NAMES.length);
        applyPreset(-1, quickPreset);
    }

    /** target -1 — весь сет, иначе индекс категории. */
    public static void applyPreset(int target, int preset) {
        boolean rb = preset == RAINBOW_PRESET;
        int rgb = rb ? 0 : PRESET_COLORS[Math.floorMod(preset, PRESET_COLORS.length)] & 0xFFFFFF;
        for (int i = 0; i < COUNT; i++) {
            if (target >= 0 && i != target) {
                continue;
            }
            enabled[i] = true;
            rainbow[i] = rb;
            if (!rb) {
                color[i] = rgb;
            }
        }
        if (target < 0 || target == 0) {
            quickPreset = Math.floorMod(preset, PRESET_NAMES.length);
        }
    }

    public static void load(Properties p) {
        for (int i = 0; i < COUNT; i++) {
            enabled[i] = Config.flag(p, "colorizer.enabled." + i, enabled[i]);
            color[i] = Config.whole(p, "colorizer.color." + i, color[i], 0, 0xFFFFFF);
            smart[i] = Config.flag(p, "colorizer.smart." + i, smart[i]);
            rainbow[i] = Config.flag(p, "colorizer.rainbow." + i, rainbow[i]);
        }
        quickPreset = Config.whole(p, "colorizer.preset", quickPreset, 0, PRESET_NAMES.length - 1);
    }

    public static void save(Properties p) {
        for (int i = 0; i < COUNT; i++) {
            Config.put(p, "colorizer.enabled." + i, enabled[i]);
            Config.put(p, "colorizer.color." + i, color[i]);
            Config.put(p, "colorizer.smart." + i, smart[i]);
            Config.put(p, "colorizer.rainbow." + i, rainbow[i]);
        }
        Config.put(p, "colorizer.preset", quickPreset);
    }

    public static int categoryOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return -1;
        }
        Item item = stack.getItem();
        if (stack.isIn(ItemTags.SWORDS)) {
            return SWORD;
        }
        if (stack.isIn(ItemTags.PICKAXES)) {
            return PICKAXE;
        }
        if (stack.isIn(ItemTags.AXES)) {
            return AXE;
        }
        if (stack.isIn(ItemTags.SHOVELS)) {
            return SHOVEL;
        }
        if (item == Items.BOW || item == Items.CROSSBOW) {
            return BOW;
        }
        if (item == Items.ELYTRA || stack.isIn(ItemTags.HEAD_ARMOR) || stack.isIn(ItemTags.CHEST_ARMOR)
                || stack.isIn(ItemTags.LEG_ARMOR) || stack.isIn(ItemTags.FOOT_ARMOR)) {
            return ARMOR;
        }
        if (item == Items.TOTEM_OF_UNDYING || item == Items.ENDER_PEARL) {
            return TOTEM;
        }
        return -1;
    }

    /** Текущий цвет категории: для радуги — квантованный по 24 шагам, чтобы кэш текстур переиспользовался. */
    public static int effectiveRgb(int cat) {
        if (cat < 0 || cat >= COUNT) {
            return 0xFFFFFF;
        }
        if (!rainbow[cat]) {
            return color[cat] & 0xFFFFFF;
        }
        int step = (int) ((System.currentTimeMillis() / 90L) % 24L);
        float hue = (step * 15f + cat * 37f) % 360f;
        return hsvToRgb(hue, 0.78f, 1f) & 0xFFFFFF;
    }

    // ---- Пиксельная перекраска ----

    private static final int PAD = 2;

    private record SourceImage(int width, int height, int[] pixels) {}

    private static final Map<Identifier, SourceImage> SOURCES = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Identifier, SourceImage> eldest) {
            return size() > 256;
        }
    };
    private static final Set<Identifier> MISSING = new java.util.HashSet<>();
    private static final LinkedHashMap<String, Identifier> TINTS = new LinkedHashMap<>(128, 0.75f, true);
    private static final Map<Identifier, RenderLayer> TINT_LAYERS = new java.util.HashMap<>();
    private static final int MAX_TEXTURES = 768;
    private static int textureSerial;
    private static final Map<BakedQuad, BakedQuad> SINGLE_REMAP =
            new IdentityHashMap<>();
    private static final Set<BakedQuad> REMAPPED = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Сбрасывает динамические текстуры и кэш пикселей (например, после F3+T или смены пака). */
    public static void clearCaches() {
        Iterator<Map.Entry<String, Identifier>> it = TINTS.entrySet().iterator();
        while (it.hasNext()) {
            Identifier id = it.next().getValue();
            it.remove();
            destroy(id);
        }
        TINT_LAYERS.clear();
        SOURCES.clear();
        MISSING.clear();
        SINGLE_REMAP.clear();
        REMAPPED.clear();
    }

    private static RenderLayer itemLayer(Identifier tinted) {
        return TINT_LAYERS.computeIfAbsent(tinted, RenderLayers::itemEntityTranslucentCull);
    }

    private static void destroy(Identifier id) {
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.getTextureManager() != null) {
                client.getTextureManager().destroyTexture(id);
            }
        } catch (Throwable ignored) {
        }
    }

    private static SourceImage source(Identifier textureId) {
        SourceImage known = SOURCES.get(textureId);
        if (known != null) {
            return known;
        }
        if (MISSING.contains(textureId)) {
            return null;
        }
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client == null || client.getResourceManager() == null) {
                return null;
            }
            var resource = client.getResourceManager().getResource(textureId);
            if (resource.isEmpty()) {
                MISSING.add(textureId);
                return null;
            }
            try (var in = resource.get().getInputStream(); NativeImage image = NativeImage.read(in)) {
                int w = image.getWidth();
                int h = image.getHeight();
                int[] pixels = new int[w * h];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        pixels[y * w + x] = image.getColorArgb(x, y);
                    }
                }
                SourceImage loaded = new SourceImage(w, h, pixels);
                SOURCES.put(textureId, loaded);
                return loaded;
            }
        } catch (Throwable e) {
            MISSING.add(textureId);
            return null;
        }
    }

    private static int[] recolorAll(SourceImage src, int rgb, boolean smart, int cat, String path) {
        int w = src.width();
        int h = src.height();
        int[] out = new int[w * h];
        int tr = (rgb >> 16) & 255;
        int tg = (rgb >> 8) & 255;
        int tb = rgb & 255;
        for (int y = 0; y < h; y++) {
            float v = (y + 0.5f) / h;
            int row = y * w;
            for (int x = 0; x < w; x++) {
                int argb = src.pixels()[row + x];
                int a = argb >>> 24;
                if (a == 0) {
                    continue;
                }
                float u = (x + 0.5f) / w;
                if (smart && keepOriginal(argb, u, v, cat, path)) {
                    out[row + x] = argb;
                    continue;
                }
                int r = (argb >> 16) & 255;
                int g = (argb >> 8) & 255;
                int b = argb & 255;
                float luma = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
                float gain = 0.32f + 1.25f * luma;
                float nr = Math.min(1f, tr / 255f * gain);
                float ng = Math.min(1f, tg / 255f * gain);
                float nb = Math.min(1f, tb / 255f * gain);
                float highlight = Math.max(0f, (luma - 0.72f) / 0.28f);
                if (highlight > 0f) {
                    float k = highlight * highlight * 0.55f;
                    nr += (1f - nr) * k;
                    ng += (1f - ng) * k;
                    nb += (1f - nb) * k;
                }
                out[row + x] = a << 24 | (int) (nr * 255f + 0.5f) << 16
                        | (int) (ng * 255f + 0.5f) << 8 | (int) (nb * 255f + 0.5f);
            }
        }
        return out;
    }

    private static boolean keepOriginal(int argb, float u, float v, int cat, String path) {
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float max = Math.max(rf, Math.max(gf, bf));
        float min = Math.min(rf, Math.min(gf, bf));
        float sat = max <= 0f ? 0f : (max - min) / max;
        float luma = 0.299f * rf + 0.587f * gf + 0.114f * bf;
        switch (cat) {
            case SWORD, PICKAXE, AXE, SHOVEL -> {
                float nx = u * 16f, ny = v * 16f;
                // Тёмная рукоять идёт по диагонали из нижнего левого угла к центру.
                return Math.abs(nx + ny - 15f) <= 2.5f && nx - ny <= -1.0f;
            }
            case BOW -> {
                float nx = u * 16f, ny = v * 16f;
                if (sat < 0.18f) {
                    return true; // серая тетива и металл
                }
                if (luma < 0.18f) {
                    return true; // тёмный контур
                }
                return Math.abs(nx - 7.5f) <= 2.6f && Math.abs(ny - 7.5f) <= 3.2f; // рукоять
            }
            case ARMOR -> {
                if (path.contains("elytra")) {
                    return false;
                }
                // Тёплые тёмные кожаные ремешки и подложка остаются исходными.
                return rf > gf + 0.055f && gf > bf + 0.01f && rf > bf + 0.12f && sat > 0.28f && luma < 0.42f;
            }
            case TOTEM -> {
                if (path.contains("ender_pearl")) {
                    return luma < 0.16f; // тёмный ободок жемчужины
                }
                // Зелёные глаза тотема не перекрашиваем.
                return gf > rf * 1.05f && gf > bf * 1.05f && sat > 0.22f;
            }
            default -> {
                return false;
            }
        }
    }

    private static Identifier textureIdOf(Identifier spriteId) {
        String path = spriteId.getPath();
        if (path.startsWith("textures/") && path.endsWith(".png")) {
            return spriteId;
        }
        if (path.endsWith(".png")) {
            return Identifier.of(spriteId.getNamespace(), "textures/" + path);
        }
        return Identifier.of(spriteId.getNamespace(), "textures/" + path + ".png");
    }

    private static boolean isLeatherOverlay(Identifier textureId) {
        String path = textureId.getPath();
        return path.contains("overlay") && path.contains("leather");
    }

    private static boolean isArmorOverlay(Identifier textureId) {
        return textureId.getPath().contains("overlay");
    }

    private static Identifier registerTinted(int width, int height, int[] pixels) {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setColorArgb(x, y, pixels[y * width + x]);
            }
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getTextureManager() == null) {
            image.close();
            return null;
        }
        if (TINTS.size() >= MAX_TEXTURES) {
            Iterator<Map.Entry<String, Identifier>> it = TINTS.entrySet().iterator();
            int remove = Math.max(1, MAX_TEXTURES / 8);
            while (it.hasNext() && remove-- > 0) {
                Identifier old = it.next().getValue();
                it.remove();
                TINT_LAYERS.remove(old);
                destroy(old);
            }
        }
        Identifier id = Identifier.of("armorhud", "colorizer/t" + (textureSerial++));
        client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "Lumen colorizer", image));
        return id;
    }

    /** Копирует тайл вместе с полями 2 px, продлевая крайние пиксели (без тёмной кромки при фильтрации). */
    private static void blitClamped(int[] src, int sw, int sh, int[] dst, int dw, int dh, int ox, int oy) {
        if (sw <= 0 || sh <= 0) {
            return;
        }
        for (int y = -PAD; y < sh + PAD; y++) {
            int dy = oy + y;
            if (dy < 0 || dy >= dh) {
                continue;
            }
            int sy = Math.max(0, Math.min(sh - 1, y));
            int srow = sy * sw;
            int drow = dy * dw;
            for (int x = -PAD; x < sw + PAD; x++) {
                int dx = ox + x;
                if (dx < 0 || dx >= dw) {
                    continue;
                }
                dst[drow + dx] = src[srow + Math.max(0, Math.min(sw - 1, x))];
            }
        }
    }

    /** Одна исходная текстура -> динамическая перекрашенная (с полями 2 px). */
    private static Identifier tintTexture(Identifier rawTextureId, int rgb, boolean smart, int cat) {
        Identifier textureId = rawTextureId;
        String path = textureId.getPath();
        if (!path.startsWith("textures/") || !path.endsWith(".png")) {
            textureId = textureIdOf(textureId);
        }
        if (smart && cat == ARMOR && isLeatherOverlay(textureId)) {
            return null; // в умном режиме декоративная накладка кожи остаётся оригинальной
        }
        String key = "S|" + textureId + "|" + rgb + "|" + (smart ? 1 : 0) + "|" + cat;
        Identifier known = TINTS.get(key);
        if (known != null) {
            return known;
        }
        SourceImage src = source(textureId);
        if (src == null) {
            return null;
        }
        int w = src.width(), h = src.height();
        int tw = w + PAD * 2, th = h + PAD * 2;
        int[] srcPixels = recolorAll(src, rgb, smart, cat, textureId.getPath());
        int[] pixels = new int[tw * th];
        blitClamped(srcPixels, w, h, pixels, tw, th, PAD, PAD);
        Identifier created = registerTinted(tw, th, pixels);
        if (created != null) {
            TINTS.put(key, created);
        }
        return created;
    }

    // ---- Предметы (иконки, рука, F5, земля) ----

    public static void applyItem(ItemRenderState state, ItemStack stack) {
        if (state == null || stack == null || stack.isEmpty()) {
            return;
        }
        int cat = categoryOf(stack);
        if (cat < 0 || !enabled[cat]) {
            return;
        }
        int rgb = effectiveRgb(cat);
        boolean isSmart = smart[cat];
        ItemRenderStateAccessor stateAccess = (ItemRenderStateAccessor) state;
        ItemRenderState.LayerRenderState[] layers = stateAccess.lumen$getLayers();
        int count = Math.min(stateAccess.lumen$getLayerCount(), layers == null ? 0 : layers.length);
        for (int li = 0; li < count; li++) {
            ItemRenderState.LayerRenderState layer = layers[li];
            if (layer == null) {
                continue;
            }
            LayerRenderStateAccessor access = (LayerRenderStateAccessor) layer;
            List<BakedQuad> quads = access.lumen$getQuads();
            if (quads == null || quads.isEmpty() || access.lumen$getRenderLayer() == null) {
                continue;
            }
            applyLayer(quads, access, rgb, isSmart, cat);
        }
    }

    private static void applyLayer(List<BakedQuad> quads, LayerRenderStateAccessor access,
            int rgb, boolean smartMode, int cat) {
        int n = quads.size();
        BakedQuad first = quads.get(0);
        Sprite firstSprite = first.sprite();
        if (firstSprite == null || firstSprite.getContents() == null) {
            return;
        }
        Identifier firstTex = textureIdOf(firstSprite.getContents().getId());
        boolean single = true;
        for (int i = 1; i < n; i++) {
            BakedQuad q = quads.get(i);
            Sprite sprite = q.sprite();
            if (sprite == null || sprite.getContents() == null
                    || !firstTex.equals(textureIdOf(sprite.getContents().getId()))) {
                single = false;
                break;
            }
        }
        if (single) {
            if (smartMode && cat == ARMOR && isLeatherOverlay(firstTex)) {
                return;
            }
            Identifier tinted = tintTexture(firstTex, rgb, smartMode, cat);
            if (tinted == null) {
                return;
            }
            for (int i = 0; i < n; i++) {
                BakedQuad q = quads.get(i);
                if (REMAPPED.contains(q)) {
                    continue;
                }
                BakedQuad mapped = SINGLE_REMAP.get(q);
                if (mapped == null) {
                    Sprite sprite = q.sprite();
                    if (sprite == null) {
                        mapped = q;
                    } else {
                        int w = Math.max(1, sprite.getContents().getWidth());
                        int h = Math.max(1, sprite.getContents().getHeight());
                        float du = sprite.getMaxU() - sprite.getMinU();
                        float dv = sprite.getMaxV() - sprite.getMinV();
                        if (du == 0f) {
                            du = 1f;
                        }
                        if (dv == 0f) {
                            dv = 1f;
                        }
                        mapped = remap(q, sprite.getMinU(), sprite.getMinV(), 1f / du, 1f / dv,
                                PAD, PAD, w, h, w + PAD * 2, h + PAD * 2);
                    }
                    if (SINGLE_REMAP.size() > 8192) {
                        SINGLE_REMAP.clear();
                        REMAPPED.clear();
                    }
                    SINGLE_REMAP.put(q, mapped);
                    REMAPPED.add(mapped);
                }
                quads.set(i, mapped);
            }
            access.lumen$setRenderLayer(itemLayer(tinted));
            clearTints(access);
            return;
        }
        // Редкий случай: в одном слое несколько спрайтов — упаковываем их в одну текстуру по горизонтали.
        List<Identifier> ids = new ArrayList<>();
        List<SourceImage> images = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Sprite sprite = quads.get(i).sprite();
            if (sprite == null || sprite.getContents() == null) {
                return;
            }
            Identifier id = textureIdOf(sprite.getContents().getId());
            if (!ids.contains(id)) {
                if (smartMode && cat == ARMOR && isLeatherOverlay(id)) {
                    return;
                }
                SourceImage img = source(id);
                if (img == null) {
                    return;
                }
                ids.add(id);
                images.add(img);
                if (ids.size() > 8) {
                    return;
                }
            }
        }
        StringBuilder key = new StringBuilder("M|");
        for (Identifier id : ids) {
            key.append(id).append(',');
        }
        key.append('|').append(rgb).append('|').append(smartMode ? 1 : 0).append('|').append(cat);
        String cacheKey = key.toString();
        int tiles = ids.size();
        int[] offX = new int[tiles];
        int maxH = 0;
        int totalW = 0;
        for (int t = 0; t < tiles; t++) {
            offX[t] = totalW;
            totalW += images.get(t).width() + PAD * 2;
            maxH = Math.max(maxH, images.get(t).height());
        }
        int totalH = maxH + PAD * 2;
        Identifier tinted = TINTS.get(cacheKey);
        if (tinted == null) {
            int[] pixels = new int[totalW * totalH];
            for (int t = 0; t < tiles; t++) {
                SourceImage img = images.get(t);
                int[] recolored = recolorAll(img, rgb, smartMode, cat, ids.get(t).getPath());
                blitClamped(recolored, img.width(), img.height(), pixels, totalW, totalH, offX[t] + PAD, PAD);
            }
            tinted = registerTinted(totalW, totalH, pixels);
            if (tinted == null) {
                return;
            }
            TINTS.put(cacheKey, tinted);
        }
        List<BakedQuad> mappedQuads = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            BakedQuad q = quads.get(i);
            Sprite sprite = q.sprite();
            Identifier id = textureIdOf(sprite.getContents().getId());
            int t = ids.indexOf(id);
            SourceImage img = images.get(t);
            float du = sprite.getMaxU() - sprite.getMinU();
            float dv = sprite.getMaxV() - sprite.getMinV();
            if (du == 0f) {
                du = 1f;
            }
            if (dv == 0f) {
                dv = 1f;
            }
            mappedQuads.add(remap(q, sprite.getMinU(), sprite.getMinV(), 1f / du, 1f / dv,
                    offX[t] + PAD, PAD, img.width(), img.height(), totalW, totalH));
        }
        quads.clear();
        quads.addAll(mappedQuads);
        access.lumen$setRenderLayer(itemLayer(tinted));
        clearTints(access);
    }

    private static void clearTints(LayerRenderStateAccessor access) {
        int[] tints = access.lumen$getTints();
        if (tints != null && tints.length > 0) {
            java.util.Arrays.fill(tints, -1);
        }
    }

    private static BakedQuad remap(BakedQuad q, float minU, float minV, float invDu, float invDv,
            float offX, float offY, float tileW, float tileH, float totalW, float totalH) {
        long uv0 = remapUv(q.packedUV0(), minU, minV, invDu, invDv, offX, offY, tileW, tileH, totalW, totalH);
        long uv1 = remapUv(q.packedUV1(), minU, minV, invDu, invDv, offX, offY, tileW, tileH, totalW, totalH);
        long uv2 = remapUv(q.packedUV2(), minU, minV, invDu, invDv, offX, offY, tileW, tileH, totalW, totalH);
        long uv3 = remapUv(q.packedUV3(), minU, minV, invDu, invDv, offX, offY, tileW, tileH, totalW, totalH);
        return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(),
                uv0, uv1, uv2, uv3, q.tintIndex(), q.face(), q.sprite(), q.shade(), q.lightEmission());
    }

    private static long remapUv(long packed, float minU, float minV, float invDu, float invDv,
            float offX, float offY, float tileW, float tileH, float totalW, float totalH) {
        float u = Vector2f.getX(packed);
        float v = Vector2f.getY(packed);
        float lu = clamp01((u - minU) * invDu);
        float lv = clamp01((v - minV) * invDv);
        float nu = (offX + lu * tileW) / totalW;
        float nv = (offY + lv * tileH) / totalH;
        return Vector2f.toLong(nu, nv);
    }

    private static float clamp01(float value) {
        return value < 0f ? 0f : Math.min(1f, value);
    }

    // ---- Надетая броня и элитры (EquipmentRenderer) ----

    private static boolean wornActive;
    private static boolean wornSmart;
    private static boolean wornTinted;
    private static int wornRgb;
    private static int wornCat;

    public static void beginWorn(ItemStack stack) {
        wornActive = false;
        wornTinted = false;
        int cat = categoryOf(stack);
        if (cat == ARMOR && enabled[cat]) {
            wornActive = true;
            wornCat = cat;
            wornSmart = smart[cat];
            wornRgb = effectiveRgb(cat);
        }
    }

    public static void endWorn() {
        wornActive = false;
        wornTinted = false;
    }

    public static Identifier wornTexture(Identifier original) {
        wornTinted = false;
        if (!wornActive || original == null) {
            return original;
        }
        String path = original.getPath();
        if (!path.endsWith(".png")) {
            return original;
        }
        if (wornSmart && isArmorOverlay(original)) {
            return original;
        }
        Identifier tinted = tintTexture(original, wornRgb, wornSmart, wornCat);
        if (tinted == null) {
            return original;
        }
        wornTinted = true;
        return tinted;
    }

    public static boolean wornTinted() {
        return wornTinted;
    }

    // ---- HSV ----

    public static int hsvToRgb(float hue, float saturation, float value) {
        float h = ((hue % 360f) + 360f) % 360f / 60f;
        float s = Math.max(0f, Math.min(1f, saturation));
        float v = Math.max(0f, Math.min(1f, value));
        int sector = (int) Math.floor(h);
        float f = h - sector;
        float p = v * (1f - s);
        float q = v * (1f - s * f);
        float t = v * (1f - s * (1f - f));
        float r, g, b;
        switch (sector % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return ((int) (r * 255f + 0.5f) & 255) << 16 | ((int) (g * 255f + 0.5f) & 255) << 8
                | ((int) (b * 255f + 0.5f) & 255);
    }

    /** Заполняет hsv[0..2]: hue 0..360, saturation/value 0..1. */
    public static void rgbToHsv(int rgb, float[] hsv) {
        float r = ((rgb >> 16) & 255) / 255f;
        float g = ((rgb >> 8) & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        float h = 0f;
        if (d > 0.00001f) {
            if (max == r) {
                h = 60f * (((g - b) / d) % 6f);
            } else if (max == g) {
                h = 60f * ((b - r) / d + 2f);
            } else {
                h = 60f * ((r - g) / d + 4f);
            }
            if (h < 0f) {
                h += 360f;
            }
        }
        hsv[0] = h;
        hsv[1] = max <= 0f ? 0f : d / max;
        hsv[2] = max;
    }
}
