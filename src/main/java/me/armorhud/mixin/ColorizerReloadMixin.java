package me.armorhud.mixin;

import java.util.concurrent.CompletableFuture;
import me.armorhud.EquipmentColorizer;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** После смены ресурспаков старые динамические текстуры больше не нужны. */
@Mixin(MinecraftClient.class)
public class ColorizerReloadMixin {
    @Inject(method = "reloadResources()Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), require = 0)
    private void armorhud$clearColorizer(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        EquipmentColorizer.clearCaches();
    }
}
