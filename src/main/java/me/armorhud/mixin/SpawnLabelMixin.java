package me.armorhud.mixin;

import me.armorhud.SpawnBoost;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.math.Box;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Отмечает момент постановки надписи в очередь: в толпе она идёт без подложки. */
@Mixin(targets = "net.minecraft.client.render.command.LabelCommandRenderer$Commands")
public class SpawnLabelMixin {
    @Inject(method = "add", at = @At("HEAD"))
    private void armorhud$flatStart(MatrixStack matrices, Vec3d pos, int y, Text label, boolean notSneaking,
            int light, double distance, CameraRenderState camera, CallbackInfo ci) {
        var client = MinecraftClient.getInstance();
        if ("Player".equals(label.getString()) && client.world != null) {
            var area = new Box(pos.x - 0.35, pos.y - 0.5, pos.z - 0.35, pos.x + 0.35, pos.y + 2.5, pos.z + 0.35);
            boolean hologram = !client.world.getEntitiesByClass(ArmorStandEntity.class, area, stand ->
                stand.isInvisible() && stand.getCustomName() != null && "Player".equals(stand.getCustomName().getString())).isEmpty();
            if (hologram) { ci.cancel(); return; }
        }
        SpawnBoost.drawingLabel = SpawnBoost.flatLabels();
    }

    @Inject(method = "add", at = @At("RETURN"))
    private void armorhud$flatEnd(MatrixStack matrices, Vec3d pos, int y, Text label, boolean notSneaking,
            int light, double distance, CameraRenderState camera, CallbackInfo ci) {
        SpawnBoost.drawingLabel = false;
    }
}
