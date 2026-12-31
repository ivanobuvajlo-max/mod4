package me.armorhud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Неоновый контур предметов и рук, «призрачное» оружие и искры на клинке.
 * Силуэт читается из текстуры или модели предмета один раз, дальше кадры ничего не создают.
 */
public final class WeaponGlow {
    private WeaponGlow() {
    }

    public static boolean items = true;
    public static boolean ghost = false;
    public static boolean sparkles = true;
    public static final String[] MODES = {"Свой", "Как тема", "Градиент", "Радуга"};
    public static int mode = 1;
    public static int hue = 265, hue2 = 195;
    public static int power = 100;      // %, 40..200
    public static int ghostAlpha = 35;  // %, 10..80

    private static final int N = 64; // разрешение силуэта

    /** Силуэт предмета в координатах 0..1: отрезки контура с нормалью и полоски заливки. */
    private static final class Shape {
        float[] edges; // x0, y0, x1, y1, nx, ny
        float[] runs;  // x0, x1, y0, y1
        int[] colors;
        /** Поворот, сдвиг и размер из display модели: [лицо/спина][правая/левая][9]. */
        final float[][][] display = new float[2][2][];
    }

    private static final Shape NONE = new Shape();
    private static final Map<Identifier, Shape> SHAPES = new HashMap<>();

    /** Цвет подсветки; at 0..1 — место на фигуре. */
    public static int color(float at) {
        float time = System.currentTimeMillis() % 100_000 / 1000f;
        return switch (mode) {
            case 0 -> hsb(hue / 360f);
            case 2 -> Solid.mix(hsb(hue / 360f), hsb(hue2 / 360f), 0.5 - 0.5 * Math.cos((at + time * 0.35f) * Math.PI * 2));
            case 3 -> hsb((at * 0.6f + time * 0.25f) % 1f);
            default -> Theme.rgb() & 0xFFFFFF;
        };
    }

    private static int hsb(float h) {
        return java.awt.Color.HSBtoRGB(h, 0.75f, 1f) & 0xFFFFFF;
    }

    /** Заменяем ли настоящую модель прозрачной. */
    public static boolean ghosted(ItemStack stack) {
        return ghost && !Ultra.enabled && !stack.isEmpty() && shape(stack) != NONE;
    }

    private static Shape shape(ItemStack stack) {
        Identifier id = stack.get(DataComponentTypes.ITEM_MODEL);
        if (id == null) {
            return NONE;
        }
        // Пока идёт перезагрузка ресурсов (смена паков), силуэты строятся заново.
        if (MinecraftClient.getInstance().getOverlay() != null) {
            SHAPES.clear();
        }
        Shape found = SHAPES.get(id);
        if (found == null) {
            try {
                found = build(id);
            } catch (Exception e) {
                found = NONE; // сложная модель (щит, трезубец, блок): без контура
            }
            SHAPES.put(id, found);
        }
        return found;
    }

    private static JsonObject json(Identifier id) throws Exception {
        var resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().getInputStream();
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static NativeImage image(String texture) throws Exception {
        Identifier id = Identifier.of(texture);
        var resource = MinecraftClient.getInstance().getResourceManager()
            .getResource(Identifier.of(id.getNamespace(), "textures/" + id.getPath() + ".png"));
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().getInputStream()) {
            return NativeImage.read(in);
        }
    }

    private static Shape build(Identifier id) throws Exception {
        JsonObject item = json(Identifier.of(id.getNamespace(), "items/" + id.getPath() + ".json"));
        String name = id.getNamespace() + ":item/" + id.getPath();
        if (item != null) {
            JsonObject model = item.getAsJsonObject("model");
            // Модели с условиями (лук и подобные) берём по обычному имени.
            if (model.has("model") && model.get("model").isJsonPrimitive()) {
                name = model.get("model").getAsString();
            }
        }
        Identifier modelId = Identifier.of(name);
        JsonObject model = json(Identifier.of(modelId.getNamespace(), "models/" + modelId.getPath() + ".json"));
        if (model == null) {
            return NONE;
        }
        int[] pixels = new int[N * N]; // ARGB, 0 — пусто
        JsonObject textures = model.has("textures") ? model.getAsJsonObject("textures") : null;
        if (textures == null) {
            return NONE;
        }
        if (model.has("elements")) {
            if (!elements(model, textures, pixels)) {
                return NONE;
            }
        } else {
            if (!textures.has("layer0")) {
                return NONE;
            }
            try (NativeImage image = image(textures.get("layer0").getAsString())) {
                if (image == null) {
                    return NONE;
                }
                int w = image.getWidth(), h = Math.min(image.getHeight(), w); // первый кадр анимации
                for (int y = 0; y < N; y++) {
                    for (int x = 0; x < N; x++) {
                        int argb = image.getColorArgb(x * w / N, (N - 1 - y) * h / N);
                        pixels[y * N + x] = (argb >>> 24) > 32 ? argb : 0;
                    }
                }
            }
        }
        Shape shape = trace(pixels);
        if (shape != NONE) {
            for (int view = 0; view < 2; view++) {
                String key = view == 0 ? "firstperson_" : "thirdperson_";
                float[] right = display(model, key + "righthand");
                if (right == null) {
                    right = view == 0 ? new float[] {0, -90, 25, 1.13f, 3.2f, 1.13f, 0.68f, 0.68f, 0.68f}
                        : new float[] {0, 0, 0, 0, 3, 1, 0.55f, 0.55f, 0.55f};
                }
                float[] left = display(model, key + "lefthand");
                shape.display[view][0] = right;
                shape.display[view][1] = left != null ? left : right;
            }
        }
        return shape;
    }

    /** Ищет положение в модели и её родителях — так лук, удочка и паки встают точно. */
    private static float[] display(JsonObject model, String key) throws Exception {
        for (int depth = 0; model != null && depth < 8; depth++) {
            if (model.has("display") && model.getAsJsonObject("display").has(key)) {
                JsonObject view = model.getAsJsonObject("display").getAsJsonObject(key);
                float[] out = {0, 0, 0, 0, 0, 0, 1, 1, 1};
                String[] parts = {"rotation", "translation", "scale"};
                for (int p = 0; p < 3; p++) {
                    if (view.has(parts[p])) {
                        for (int i = 0; i < 3; i++) {
                            out[p * 3 + i] = (float) view.getAsJsonArray(parts[p]).get(i).getAsDouble();
                        }
                    }
                }
                return out;
            }
            if (!model.has("parent")) {
                return null;
            }
            Identifier parent = Identifier.of(model.get("parent").getAsString());
            model = json(Identifier.of(parent.getNamespace(), "models/" + parent.getPath() + ".json"));
        }
        return null;
    }

    /** Объёмные модели: силуэт — объединение прямоугольников элементов спереди. */
    private static boolean elements(JsonObject model, JsonObject textures, int[] pixels) throws Exception {
        NativeImage image = null;
        String loaded = "";
        boolean any = false;
        try {
            for (JsonElement entry : model.getAsJsonArray("elements")) {
                JsonObject element = entry.getAsJsonObject();
                var from = element.getAsJsonArray("from");
                var to = element.getAsJsonArray("to");
                JsonObject faces = element.getAsJsonObject("faces");
                if (!faces.has("south")) {
                    continue;
                }
                JsonObject face = faces.getAsJsonObject("south");
                String key = face.get("texture").getAsString().substring(1);
                if (!textures.has(key)) {
                    continue;
                }
                String texture = textures.get(key).getAsString();
                if (!texture.equals(loaded)) {
                    if (image != null) {
                        image.close();
                    }
                    image = image(texture);
                    loaded = texture;
                }
                if (image == null) {
                    continue;
                }
                int argb = 0xFFFFFFFF;
                if (face.has("uv")) {
                    var uv = face.getAsJsonArray("uv");
                    double u = (uv.get(0).getAsDouble() + uv.get(2).getAsDouble()) / 32;
                    double v = (uv.get(1).getAsDouble() + uv.get(3).getAsDouble()) / 32;
                    argb = image.getColorArgb((int) Math.max(0, Math.min(image.getWidth() - 1, u * image.getWidth())),
                        (int) Math.max(0, Math.min(image.getHeight() - 1, v * image.getHeight())));
                }
                int x0 = cell(from.get(0).getAsDouble()), x1 = cell(to.get(0).getAsDouble());
                int y0 = cell(from.get(1).getAsDouble()), y1 = cell(to.get(1).getAsDouble());
                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        pixels[y * N + x] = argb | 0xFF000000;
                        any = true;
                    }
                }
            }
        } finally {
            if (image != null) {
                image.close();
            }
        }
        return any;
    }

    private static int cell(double model) {
        return (int) Math.max(0, Math.min(N, Math.round(model * N / 16)));
    }

    private static boolean filled(int[] p, int x, int y) {
        return x >= 0 && y >= 0 && x < N && y < N && p[y * N + x] != 0;
    }

    private static Shape trace(int[] p) {
        float[] edges = new float[N * N * 6];
        int e = 0;
        // Границы пикселей склеиваются в длинные отрезки: по горизонтали и вертикали.
        for (int side = 0; side < 4; side++) {
            boolean vertical = side < 2;
            int out = side % 2 == 0 ? -1 : 1;
            for (int line = 0; line < N; line++) {
                int start = -1;
                for (int i = 0; i <= N; i++) {
                    int x = vertical ? line : i, y = vertical ? i : line;
                    boolean border = i < N && filled(p, x, y)
                        && !filled(p, x + (vertical ? out : 0), y + (vertical ? 0 : out));
                    if (border && start < 0) {
                        start = i;
                    } else if (!border && start >= 0) {
                        float at = (line + (out > 0 ? 1 : 0)) / (float) N, a = start / (float) N, b = i / (float) N;
                        if (e + 6 <= edges.length) {
                            edges[e++] = vertical ? at : a;
                            edges[e++] = vertical ? a : at;
                            edges[e++] = vertical ? at : b;
                            edges[e++] = vertical ? b : at;
                            edges[e++] = vertical ? out : 0;
                            edges[e++] = vertical ? 0 : out;
                        }
                        start = -1;
                    }
                }
            }
        }
        if (e == 0) {
            return NONE;
        }
        float[] runs = new float[N * N * 4];
        int[] colors = new int[N * N];
        int r = 0;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N;) {
                int argb = p[y * N + x], end = x + 1;
                while (end < N && p[y * N + end] == argb) {
                    end++;
                }
                if (argb != 0) {
                    colors[r] = argb & 0xFFFFFF;
                    runs[r * 4] = x / (float) N;
                    runs[r * 4 + 1] = end / (float) N;
                    runs[r * 4 + 2] = y / (float) N;
                    runs[r * 4 + 3] = (y + 1) / (float) N;
                    r++;
                }
                x = end;
            }
        }
        Shape shape = new Shape();
        shape.edges = java.util.Arrays.copyOf(edges, e);
        shape.runs = java.util.Arrays.copyOf(runs, r * 4);
        shape.colors = java.util.Arrays.copyOf(colors, r);
        return shape;
    }

    /** Отложенная отрисовка: по одному объекту на каждое место, без новых объектов в кадре. */
    private static final class Job implements OrderedRenderCommandQueue.Custom {
        Shape shape;
        float x0, x1;

        @Override
        public void render(MatrixStack.Entry entry, VertexConsumer consumer) {
            if (shape != null) {
                item(entry, consumer, shape);
            } else {
                arm(entry, consumer, x0, x1);
            }
        }
    }

    private static final Job[] JOBS = new Job[8];

    static {
        for (int i = 0; i < JOBS.length; i++) {
            JOBS[i] = new Job();
        }
    }

    private static void submit(MatrixStack matrices, OrderedRenderCommandQueue queue, int slot, Shape shape,
            float x0, float x1) {
        Job job = JOBS[slot];
        job.shape = shape;
        job.x0 = x0;
        job.x1 = x1;
        queue.submitCustom(matrices, RenderLayers.debugQuads(), job);
    }

    /** Предмет от первого лица: повторяет ванильное положение предмета в руке. */
    public static void firstPerson(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, boolean left) {
        if (Ultra.enabled || !items && !ghost) {
            return;
        }
        Shape shape = shape(stack);
        if (shape == NONE) {
            return;
        }
        matrices.push();
        pose(matrices, shape.display[0][left ? 1 : 0], left);
        submit(matrices, queue, left ? 1 : 0, shape, 0, 0);
        matrices.pop();
    }

    /** Предмет от третьего лица: matrices стоят там, где ваниль рисует предмет. */
    public static void thirdPerson(MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, boolean left) {
        if (Ultra.enabled || !items && !ghost) {
            return;
        }
        // Свои модели видны только от первого лица, в F5 рисуется обычный предмет.
        Shape shape = shape(stack);
        if (shape == NONE) {
            return;
        }
        matrices.push();
        pose(matrices, shape.display[1][left ? 1 : 0], left);
        submit(matrices, queue, left ? 3 : 2, shape, 0, 0);
        matrices.pop();
    }

    /** Повторяет ванильное применение display: левая рука зеркалится. */
    private static void pose(MatrixStack matrices, float[] d, boolean left) {
        float side = left ? -1f : 1f;
        matrices.translate(side * d[3] / 16f, d[4] / 16f, d[5] / 16f);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(d[0]));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * d[1]));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * d[2]));
        matrices.scale(d[6], d[7], d[8]);
        matrices.translate(-0.5f, -0.5f, -0.5f);
    }

    /** Контур руки; x0..x1 — ширина руки в пикселях модели, высота и глубина ванильные. */
    static void armBox(MatrixStack matrices, OrderedRenderCommandQueue queue, int slot, float x0, float x1) {
        submit(matrices, queue, slot, null, x0 / 16f, x1 / 16f);
    }

    private static int argb(double alpha, int rgb) {
        return (int) Math.max(0, Math.min(255, alpha)) << 24 | rgb;
    }

    private static void v(MatrixStack.Entry e, VertexConsumer c, float x, float y, float z, int argb) {
        c.vertex(e, x, y, z).color(argb);
    }

    private static void item(MatrixStack.Entry entry, VertexConsumer consumer, Shape shape) {
        float front = 8.56f / 16f, back = 7.44f / 16f;
        if (ghost) {
            int alpha = ghostAlpha * 255 / 100;
            float[] runs = shape.runs;
            for (int i = 0, n = 0; i < runs.length; i += 4, n++) {
                int rgb = Solid.mix(shape.colors[n], color(runs[i + 2]), 0.45);
                int c = argb(alpha, rgb);
                for (int face = 0; face < 2; face++) {
                    float z = face == 0 ? front : back;
                    v(entry, consumer, runs[i], runs[i + 2], z, c);
                    v(entry, consumer, runs[i + 1], runs[i + 2], z, c);
                    v(entry, consumer, runs[i + 1], runs[i + 3], z, c);
                    v(entry, consumer, runs[i], runs[i + 3], z, c);
                }
            }
        }
        double k = power / 100.0 * (0.88 + 0.12 * Math.sin(System.currentTimeMillis() % 100_000 / 380.0));
        float[] edges = shape.edges;
        if (items || ghost) {
            float halo = 0.055f * (float) Math.min(1.6, 0.5 + k * 0.5);
            for (int i = 0; i < edges.length; i += 6) {
                float x0 = edges[i], y0 = edges[i + 1], x1 = edges[i + 2], y1 = edges[i + 3];
                float nx = edges[i + 4], ny = edges[i + 5];
                int rgb = color((x0 + y0) * 0.5f);
                int core = argb(230 * k, HandGlow.lighten(rgb)), soft = argb(120 * k, rgb), none = rgb;
                for (int face = 0; face < 2; face++) {
                    float z = face == 0 ? front : back;
                    strip(entry, consumer, x0, y0, x1, y1, nx, ny, 0f, 0.012f, z, core, core);
                    strip(entry, consumer, x0, y0, x1, y1, nx, ny, 0.012f, halo, z, soft, none);
                }
            }
        }
        if (sparkles) {
            sparkles(entry, consumer, edges, front + 0.01f);
        }
    }

    private static void strip(MatrixStack.Entry e, VertexConsumer c, float x0, float y0, float x1, float y1,
            float nx, float ny, float near, float far, float z, int inner, int outer) {
        v(e, c, x0 + nx * near, y0 + ny * near, z, inner);
        v(e, c, x1 + nx * near, y1 + ny * near, z, inner);
        v(e, c, x1 + nx * far, y1 + ny * far, z, outer);
        v(e, c, x0 + nx * far, y0 + ny * far, z, outer);
    }

    /** Семь звёздочек: вспыхивают у случайной точки контура, всплывают и тают. */
    private static void sparkles(MatrixStack.Entry entry, VertexConsumer consumer, float[] edges, float z) {
        int count = edges.length / 6;
        long now = System.currentTimeMillis();
        for (int i = 0; i < 7; i++) {
            long shifted = now + i * 131L;
            float life = shifted % 900 / 900f;
            long cycle = shifted / 900;
            int at = (int) Math.floorMod((cycle * 31 + i * 17) * 2654435761L >>> 8, (long) count) * 6;
            float glow = (float) Math.sin(Math.PI * life);
            float x = (edges[at] + edges[at + 2]) * 0.5f + edges[at + 4] * (0.02f + 0.05f * life);
            float y = (edges[at + 1] + edges[at + 3]) * 0.5f + edges[at + 5] * (0.02f + 0.05f * life) + 0.06f * life;
            float s = 0.05f * glow, t = s * 0.16f;
            int c = argb(240 * glow, HandGlow.lighten(color(i / 7f)));
            v(entry, consumer, x - s, y, z, c);
            v(entry, consumer, x, y - t, z, c);
            v(entry, consumer, x + s, y, z, c);
            v(entry, consumer, x, y + t, z, c);
            v(entry, consumer, x, y - s, z, c);
            v(entry, consumer, x + t, y, z, c);
            v(entry, consumer, x, y + s, z, c);
            v(entry, consumer, x - t, y, z, c);
        }
    }

    /** Двенадцать светящихся рёбер руки: яркая нить и два слоя ореола. */
    private static void arm(MatrixStack.Entry e, VertexConsumer c, float x0, float x1) {
        double k = power / 100.0;
        float y0 = -2f / 16f, y1 = 10f / 16f, z0 = -2f / 16f, z1 = 2f / 16f;
        for (int layer = 0; layer < 3; layer++) {
            float w = (layer == 0 ? 0.1f : layer == 1 ? 0.3f : 0.65f) / 16f;
            double alpha = (layer == 0 ? 220 : layer == 1 ? 75 : 30) * k;
            for (int i = 0; i < 4; i++) {
                float xa = (i & 1) == 0 ? x0 : x1, ya = (i & 2) == 0 ? y0 : y1;
                float za = (i & 1) == 0 ? z0 : z1, zb = (i & 2) == 0 ? z0 : z1;
                edge(e, c, x0, ya, za, x1, ya, za, w, alpha, 0.2f * i);
                edge(e, c, xa, y0, zb, xa, y1, zb, w, alpha, 0.2f * i);
                edge(e, c, xa, ya, z0, xa, ya, z1, w, alpha, 0.2f * i);
            }
        }
    }

    /** Ребро как тонкий брусок из двух скрещённых полос. */
    private static void edge(MatrixStack.Entry e, VertexConsumer c, float ax, float ay, float az,
            float bx, float by, float bz, float w, double alpha, float at) {
        int a = argb(alpha, color(at)), b = argb(alpha, color(at + 0.3f));
        float ux = ay == by && az == bz ? 0 : w, uy = ux == 0 ? w : 0;
        v(e, c, ax - ux, ay - uy, az, a);
        v(e, c, ax + ux, ay + uy, az, a);
        v(e, c, bx + ux, by + uy, bz, b);
        v(e, c, bx - ux, by - uy, bz, b);
        float vz = az == bz ? w : 0, vy = vz == 0 ? w : 0;
        v(e, c, ax, ay - vy, az - vz, a);
        v(e, c, ax, ay + vy, az + vz, a);
        v(e, c, bx, by + vy, bz + vz, b);
        v(e, c, bx, by - vy, bz - vz, b);
    }
}
