package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps vanilla view-vector/camera pitch separate from the rendered swim-body pitch. */
@Mixin(value = Entity.class, remap = false)
public abstract class EntityViewPitchMixin {
    @Inject(method = "getViewXRot(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void runview$useIndependentCameraPitch(
            float partialTick,
            CallbackInfoReturnable<Float> cir
    ) {
        if ((Object) this instanceof LocalPlayer player
                && Minecraft.getInstance().player == player
                && RunViewState.isIndependentCameraActive(player)) {
            cir.setReturnValue(RunViewState.getCameraPitch(player));
        }
    }
}
