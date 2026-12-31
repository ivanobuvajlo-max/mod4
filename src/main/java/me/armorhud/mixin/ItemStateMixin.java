package me.armorhud.mixin;

import me.armorhud.ItemGround;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemStateMixin implements ItemGround {
    @Unique
    private boolean armorhud$ground, armorhud$close;

    @Override
    public void armorhud$set(boolean onGround, boolean near) {
        armorhud$ground = onGround;
        armorhud$close = near;
    }

    @Override
    public boolean armorhud$onGround() {
        return armorhud$ground;
    }

    @Override
    public boolean armorhud$near() {
        return armorhud$close;
    }
}
