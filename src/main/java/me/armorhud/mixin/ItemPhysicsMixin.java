package me.armorhud.mixin;

import me.armorhud.ItemGround;
import me.armorhud.Pvp;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Выброшенные предметы кувыркаются в полёте и ложатся плашмя. */
@Mixin(ItemEntityRenderer.class)
public class ItemPhysicsMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/ItemEntity;Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;F)V",
        at = @At("TAIL"), require = 1)
    private void armorhud$ground(ItemEntity entity, ItemEntityRenderState state, float delta, CallbackInfo ci) {
        if (!Pvp.itemPhysics) {
            return;
        }
        var player = MinecraftClient.getInstance().player;
        ((ItemGround) state).armorhud$set(entity.isOnGround(), player != null && entity.squaredDistanceTo(player) < 3.0);
    }

    @Unique
    private final Random armorhud$random = Random.create();

    // Свой рендер целиком: не зависит от того, какой вызов стоит внутри ванильного метода.
    @Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
        at = @At("HEAD"), cancellable = true, require = 1)
    private void armorhud$lay(ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue,
            CameraRenderState camera, CallbackInfo ci) {
        if (!Pvp.itemPhysics || state.itemRenderState.isEmpty()) {
            return;
        }
        ItemGround ground = (ItemGround) state;
        boolean flat = !state.itemRenderState.isSideLit(); // блоки не кладём на бок
        Box box = state.itemRenderState.getModelBoundingBox();
        float middle = (float) (box.minY + box.maxY) / 2f;
        float lift = flat ? 0.03f + (state.renderedAmount - 1) * 0.02f : -(float) box.minY + 0.01f;
        boolean falling = !ground.armorhud$onGround();
        matrices.push();
        matrices.translate(0f, falling ? lift + 0.15f : lift, 0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(state.uniqueOffset));
        if (ground.armorhud$near()) {
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(state.age * 0.35f) * 7f));
        }
        if (falling) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((state.age * 14f + state.uniqueOffset * 57f) % 360f));
        } else if (flat) {
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90f));
        }
        if (falling || flat) {
            matrices.translate(0f, -middle, 0f); // вращаем вокруг середины модели
        }
        ItemEntityRenderer.render(matrices, queue, state.light, state, armorhud$random);
        matrices.pop();
        ci.cancel();
    }
}
