package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The vanilla use-item packet contains the player's body rotation. For an
 * Ender Pearl only, temporarily provide the independent camera rotation so
 * both local prediction and the server receive the direction being viewed.
 */
@Mixin(value = MultiPlayerGameMode.class, remap = false)
public abstract class MultiPlayerGameModeEnderPearlAimMixin {
    @Unique
    private boolean runview$pearlRotationOverridden;
    @Unique
    private LocalPlayer runview$pearlPlayer;
    @Unique
    private float runview$savedBodyYaw;
    @Unique
    private float runview$savedBodyYawOld;
    @Unique
    private float runview$savedBodyPitch;
    @Unique
    private float runview$savedBodyPitchOld;

    @Inject(
            method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"),
            remap = false
    )
    private void runview$beginPearlUseWithCameraRotation(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!(player instanceof LocalPlayer localPlayer)
                || Minecraft.getInstance().player != localPlayer
                || !localPlayer.getItemInHand(hand).is(Items.ENDER_PEARL)
                || !RunViewState.isIndependentCameraActive(localPlayer)) {
            return;
        }

        runview$pearlPlayer = localPlayer;
        runview$savedBodyYaw = localPlayer.getYRot();
        runview$savedBodyYawOld = localPlayer.yRotO;
        runview$savedBodyPitch = localPlayer.getXRot();
        runview$savedBodyPitchOld = localPlayer.xRotO;
        runview$pearlRotationOverridden = true;

        localPlayer.setYRot(RunViewState.getCameraYaw(localPlayer));
        localPlayer.setXRot(RunViewState.getCameraPitch(localPlayer));
    }

    @Inject(
            method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"),
            remap = false
    )
    private void runview$restorePearlBodyRotation(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!runview$pearlRotationOverridden) {
            return;
        }

        LocalPlayer localPlayer = runview$pearlPlayer;
        if (localPlayer != null) {
            localPlayer.setYRot(runview$savedBodyYaw);
            localPlayer.yRotO = runview$savedBodyYawOld;
            localPlayer.setXRot(runview$savedBodyPitch);
            localPlayer.xRotO = runview$savedBodyPitchOld;
        }

        runview$pearlRotationOverridden = false;
        runview$pearlPlayer = null;
    }
}
