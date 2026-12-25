package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the third-person model's idle body/head pose independent from vanilla
 * mouse-look. Camera yaw itself remains fully vanilla while the player is idle.
 */
@Mixin(value = LocalPlayer.class, remap = false)
public abstract class LocalPlayerIdlePoseMixin {
    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void runview$restoreIdleThirdPersonPose(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (Minecraft.getInstance().player == player) {
            RunViewState.restoreIdleThirdPersonPose(player);
        }
    }
}
