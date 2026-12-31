package me.armorhud.mixin;

import me.armorhud.Fog;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.world.World;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(FogRenderer.class)
public class FogRendererMixin {
    @ModifyArgs(
        method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
    private void armorhud$fog(Args args) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (Fog.preset == 0 && !Fog.sync || client.world == null || client.player == null
                || client.world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        // Под водой, в лаве и при слепоте туман не трогаем: это было бы уже читом.
        Camera camera = client.gameRenderer.getCamera();
        if (camera.getSubmersionType() != CameraSubmersionType.NONE
                || client.player.hasStatusEffect(StatusEffects.BLINDNESS)
                || client.player.hasStatusEffect(StatusEffects.DARKNESS)) {
            return;
        }

        Vector4f color = args.get(2);
        Fog.tint(color);
        color.w = Fog.marker();

        // Math.min: туман может только приблизиться, видеть дальше обычного нельзя.
        float end = Math.max(16, Fog.end);
        float start = Math.min(Fog.start, end - 8);
        args.set(3, Math.min(args.<Float>get(3), start));
        args.set(4, Math.min(args.<Float>get(4), end));
        // Туман по дальности прорисовки: прячет край чанков.
        args.set(5, Math.min(args.<Float>get(5), end * 0.7f));
        args.set(6, Math.min(args.<Float>get(6), end));
        args.set(7, Math.min(args.<Float>get(7), end));
        args.set(8, Math.min(args.<Float>get(8), end * 2f));
    }
}
