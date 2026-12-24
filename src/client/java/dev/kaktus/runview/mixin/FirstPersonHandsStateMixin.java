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
 * Keeps the vanilla first-person hand bob tied to body rotation while RunView
 * separates the camera yaw from the player's body yaw.
 */
@Mixin(targets = "net.minecraft.client.player.FirstPersonHandsAndItems", remap = false)
public abstract class FirstPersonHandsStateMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/player/LocalPlayer;FLnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void runview$useBodyYawForVanillaHandBob(
            LocalPlayer player,
            float partialTicks,
            FirstPersonHandsAndItemsRenderState state,
            CallbackInfo ci
    ) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != player
                || !minecraft.options.getCameraType().isFirstPerson()
                || !RunViewState.isEnabledInCurrentPerspective(player)) {
            return;
        }

        // FirstPersonHandsAndItemsRenderer applies a small yaw bob using:
        // (state.viewYRot - state.yBob) * 0.1F.
        // Vanilla assumes view yaw and body yaw are related. RunView breaks that
        // assumption intentionally, so use interpolated BODY yaw for this render
        // calculation only. Camera yaw, crosshair direction, mouse-look and world
        // interaction are not changed.
        float bodyYaw = RunViewState.interpolateBodyYaw(player, partialTicks);
        state.viewYRot = bodyYaw;
    }
}
