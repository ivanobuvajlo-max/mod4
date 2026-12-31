package me.armorhud.mixin;

import me.armorhud.SlotMarks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public class SlotMarkMixin {
    @Inject(method = "drawSlot(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/screen/slot/Slot;II)V", at = @At("HEAD"), require = 1)
    private void armorhud$back(DrawContext context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        SlotMarks.back(context, slot.getStack(), slot.x, slot.y);
    }

    @Inject(method = "drawSlot(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/screen/slot/Slot;II)V", at = @At("TAIL"), require = 1)
    private void armorhud$front(DrawContext context, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        SlotMarks.front(context, slot.getStack(), slot.x, slot.y);
    }
}
