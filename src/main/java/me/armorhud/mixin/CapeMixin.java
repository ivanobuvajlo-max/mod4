package me.armorhud.mixin;

import java.util.Optional;
import me.armorhud.Capes;
import me.armorhud.Skins;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Подменяет скин, плащ и рисунок элитр только у своего игрока. */
@Mixin(AbstractClientPlayerEntity.class)
public class CapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void armorhud$cape(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this != MinecraftClient.getInstance().player) {
            return;
        }
        Optional<AssetInfo.TextureAssetInfo> body = Optional.ofNullable(Skins.texture());
        Optional<AssetInfo.TextureAssetInfo> cape = Capes.cape > 0 ? Optional.of(Capes.texture()) : Optional.empty();
        if (body.isPresent() || cape.isPresent()) {
            cir.setReturnValue(cir.getReturnValue().withOverride(
                SkinTextures.SkinOverride.create(body, cape, cape, Optional.empty())));
        }
    }
}
