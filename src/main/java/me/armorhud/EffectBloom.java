package me.armorhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.PostEffectProcessor;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.FrameGraphBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.Handle;
import net.minecraft.util.Identifier;

/**
 * Изолированное свечение. Эффекты мода рисуются в отдельный буфер (проверяя глубину мира),
 * размывается только он, затем резкий слой и ореол прибавляются к кадру.
 * Мир в размытии не участвует. Если эффектов в кадре нет, буфер не очищается и проходов нет.
 */
public final class EffectBloom {
    private EffectBloom() {
    }

    public static boolean isolated = true;
    public static int intensity = 2; // 1..5
    public static int spread = 2;    // 1..3

    private static final Identifier FX = Identifier.of("armorhud", "fx");
    private static final Identifier[][] IDS = new Identifier[5][3];
    private static final Set<Identifier> TARGET_IDS = Set.of(PostEffectProcessor.MAIN, FX);

    private static SimpleFramebuffer target;
    private static PostEffectProcessor effect;
    private static boolean collecting, dirty, failed;

    /** Заменяет ли этот режим обычный Bloom по всему кадру. */
    static boolean replaces() {
        return isolated && !failed;
    }

    /** Начало прохода эффектов в мире. */
    static void begin() {
        collecting = false;
        dirty = false;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Bloom.enabled || !replaces() || Ultra.enabled || client.world == null || shaderPack()) {
            release();
            return;
        }
        if (IDS[intensity - 1][spread - 1] == null) {
            IDS[intensity - 1][spread - 1] = Identifier.of("armorhud", "fxbloom_" + intensity + "_" + spread);
        }
        // Эффект берём заранее: если шейдер не загрузился, рисуем прямо в кадр и ничего не теряем.
        effect = client.getShaderLoader().loadPostEffect(IDS[intensity - 1][spread - 1], TARGET_IDS);
        collecting = effect != null;
    }

    /** Замена layer.draw(built) для светящихся слоёв. */
    static void draw(RenderLayer layer, BuiltBuffer built) {
        if (!collecting) {
            layer.draw(built);
            return;
        }
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        if (target == null || target.textureWidth != main.textureWidth || target.textureHeight != main.textureHeight) {
            release();
            target = new SimpleFramebuffer("armorhud effects", main.textureWidth, main.textureHeight, false);
            dirty = false;
        }
        if (!dirty) {
            RenderSystem.getDevice().createCommandEncoder().clearColorTexture(target.getColorAttachment(), 0);
            dirty = true;
        }
        GpuTextureView color = RenderSystem.outputColorTextureOverride;
        GpuTextureView depth = RenderSystem.outputDepthTextureOverride;
        RenderSystem.outputColorTextureOverride = target.getColorAttachmentView();
        // Глубина основного мира: блоки перекрывают эффекты и в этом буфере.
        RenderSystem.outputDepthTextureOverride = depth != null ? depth : main.getDepthAttachmentView();
        try {
            layer.draw(built);
        } finally {
            RenderSystem.outputColorTextureOverride = color;
            RenderSystem.outputDepthTextureOverride = depth;
        }
    }

    /** После мира и до руки: рука и HUD остаются поверх свечения. */
    public static void composite() {
        if (!collecting) {
            return;
        }
        collecting = false;
        if (!dirty) {
            return;
        }
        Framebuffer main = MinecraftClient.getInstance().getFramebuffer();
        try {
            FrameGraphBuilder graph = new FrameGraphBuilder();
            Handle<Framebuffer> out = graph.createObjectNode("armorhud fx main", main);
            Handle<Framebuffer> fx = graph.createObjectNode("armorhud fx layer", target);
            effect.render(graph, main.textureWidth, main.textureHeight, new PostEffectProcessor.FramebufferSet() {
                private Handle<Framebuffer> mainHandle = out;
                private Handle<Framebuffer> fxHandle = fx;

                @Override
                public void set(Identifier id, Handle<Framebuffer> handle) {
                    if (id.equals(FX)) {
                        fxHandle = handle;
                    } else {
                        mainHandle = handle;
                    }
                }

                @Override
                public Handle<Framebuffer> get(Identifier id) {
                    if (id.equals(FX)) {
                        return fxHandle;
                    }
                    return id.equals(PostEffectProcessor.MAIN) ? mainHandle : null;
                }
            });
            graph.run(PostPool.POOL);
        } catch (RuntimeException e) {
            failed = true; // со следующего кадра эффекты снова рисуются напрямую
            release();
            e.printStackTrace();
        }
    }

    private static void release() {
        if (target != null) {
            target.delete();
            target = null;
        }
    }

    private static java.lang.reflect.Method inUse;
    private static Object irisApi;
    private static boolean irisChecked;

    /** С включённым шейдерпаком Iris сам управляет буферами: не вмешиваемся. */
    private static boolean shaderPack() {
        if (!irisChecked) {
            irisChecked = true;
            if (FabricLoader.getInstance().isModLoaded("iris")) {
                try {
                    Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                    irisApi = api.getMethod("getInstance").invoke(null);
                    inUse = api.getMethod("isShaderPackInUse");
                } catch (ReflectiveOperationException e) {
                    e.printStackTrace();
                }
            }
        }
        if (inUse == null) {
            return false;
        }
        try {
            return (Boolean) inUse.invoke(irisApi);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    static void load(java.util.Properties p) {
        isolated = Config.flag(p, "fxbloom.on", isolated);
        intensity = Config.whole(p, "fxbloom.intensity", intensity, 1, 5);
        spread = Config.whole(p, "fxbloom.spread", spread, 1, 3);
    }

    static void save(java.util.Properties p) {
        Config.put(p, "fxbloom.on", isolated);
        Config.put(p, "fxbloom.intensity", intensity);
        Config.put(p, "fxbloom.spread", spread);
    }
}
