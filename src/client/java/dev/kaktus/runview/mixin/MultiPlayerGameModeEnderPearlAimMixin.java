package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Several throwable items send the player's rotation in ServerboundUseItemPacket.
 * Temporarily use the independent camera rotation for those items, then restore
 * the movement-facing body rotation immediately after vanilla has sent the action.
 */
@Mixin(value = MultiPlayerGameMode.class, remap = false)
public abstract class MultiPlayerGameModeEnderPearlAimMixin {
    @Unique
    private boolean runview$throwRotationOverridden;
    @Unique
    private LocalPlayer runview$throwPlayer;
    @Unique
    private float runview$savedBodyYaw;
    @Unique
    private float runview$savedBodyYawOld;
    @Unique
    private float runview$savedBodyPitch;
    @Unique
    private float runview$savedBodyPitchOld;

    @Unique
    private static boolean runview$isCameraDirectedThrowable(ItemStack stack) {
        return stack.is(Items.ENDER_PEARL)
                || stack.is(Items.WIND_CHARGE)
                || stack.is(Items.SNOWBALL)
                || stack.is(Items.EGG)
                || stack.is(Items.SPLASH_POTION)
                || stack.is(Items.LINGERING_POTION)
                || stack.is(Items.EXPERIENCE_BOTTLE);
    }

    @Inject(
            method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"),
            remap = false
    )
    private void runview$beginThrowableUseWithCameraRotation(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!(player instanceof LocalPlayer localPlayer)
                || Minecraft.getInstance().player != localPlayer
                || !runview$isCameraDirectedThrowable(localPlayer.getItemInHand(hand))
                || !RunViewState.isIndependentCameraActive(localPlayer)) {
            return;
        }

        runview$throwPlayer = localPlayer;
        runview$savedBodyYaw = localPlayer.getYRot();
        runview$savedBodyYawOld = localPlayer.yRotO;
        runview$savedBodyPitch = localPlayer.getXRot();
        runview$savedBodyPitchOld = localPlayer.xRotO;
        runview$throwRotationOverridden = true;

        localPlayer.setYRot(RunViewState.getCameraYaw(localPlayer));
        localPlayer.setXRot(RunViewState.getCameraPitch(localPlayer));
    }

    @Inject(
            method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("RETURN"),
            remap = false
    )
    private void runview$restoreThrowableBodyRotation(
            Player player,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!runview$throwRotationOverridden) {
            return;
        }

        LocalPlayer localPlayer = runview$throwPlayer;
        if (localPlayer != null) {
            localPlayer.setYRot(runview$savedBodyYaw);
            localPlayer.yRotO = runview$savedBodyYawOld;
            localPlayer.setXRot(runview$savedBodyPitch);
            localPlayer.xRotO = runview$savedBodyPitchOld;
        }

        runview$throwRotationOverridden = false;
        runview$throwPlayer = null;
    }
}
