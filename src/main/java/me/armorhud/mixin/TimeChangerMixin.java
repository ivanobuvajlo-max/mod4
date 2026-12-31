package me.armorhud.mixin;

import me.armorhud.TimeChanger;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Time Changer: подменяет время суток из пакета сервера и останавливает его ход. */
@Mixin(ClientWorld.class)
public class TimeChangerMixin {
    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private long armorhud$timeOfDay(long timeOfDay) {
        return TimeChanger.fromServer(timeOfDay);
    }

    @ModifyVariable(method = "setTime", at = @At("HEAD"), argsOnly = true)
    private boolean armorhud$freeze(boolean tickTimeOfDay) {
        return TimeChanger.ticking(tickTimeOfDay);
    }
}
