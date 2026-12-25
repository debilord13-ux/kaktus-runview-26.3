package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the vanilla hand render state's yaw tied to the interpolated BODY yaw
 * while independent camera mode is active. At rest, the mixin does nothing and
 * vanilla uses the normal view yaw.
 */
@Mixin(targets = "net.minecraft.client.player.FirstPersonHandsAndItems", remap = false)
public abstract class FirstPersonHandsStateMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/player/LocalPlayer;FLnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void runview$useInterpolatedBodyYawForVanillaHandBob(
            LocalPlayer player,
            float partialTicks,
            FirstPersonHandsAndItemsRenderState state,
            CallbackInfo ci
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != player
                || !minecraft.options.getCameraType().isFirstPerson()
                || !RunViewState.isIndependentCameraActive(player)) {
            return;
        }

        // Interpolate the body-specific yaw fields. Using yRotO here was wrong:
        // yRot is also used by the view/camera path and can diverge from the model.
        state.viewYRot = RunViewState.interpolateBodyYaw(player, partialTicks);
    }
}
