package me.armorhud.mixin;

import me.armorhud.HitColorState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class HitColorStateMixin implements HitColorState {
    @Unique
    private int armorhud$level;

    @Override
    public int armorhud$hitLevel() {
        return armorhud$level;
    }

    @Override
    public void armorhud$hitLevel(int level) {
        armorhud$level = level;
    }
}
