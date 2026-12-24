package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LocalPlayer.class, remap = false)
public abstract class LocalPlayerViewMixin {
    @Inject(method = "getViewYRot(F)F", at = @At("HEAD"), cancellable = true, remap = false)
    private void runview$useIndependentCameraYaw(float partialTick, CallbackInfoReturnable<Float> cir) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (Minecraft.getInstance().player == player
                && !RunViewState.updateFallFlyingState(player)) {
            cir.setReturnValue(RunViewState.getCameraYaw(player));
        }
        // During elytra flight the injection deliberately leaves vanilla's
        // getViewYRot result untouched so mouse-look and flight steering work.
    }
}
