package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
public abstract class EntityTurnMixin {
    @Shadow(remap = false)
    public float yRotO;

    @Unique
    private boolean runview$capturingMouseYaw;
    @Unique
    private float runview$savedBodyYaw;
    @Unique
    private float runview$savedBodyYawOld;

    @Inject(method = "turn(DD)V", at = @At("HEAD"), remap = false)
    private void runview$beginIndependentMouseLook(double mouseX, double mouseY, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!((Object) this instanceof LocalPlayer player)
                || minecraft.player != player
                || minecraft.getCameraEntity() != player
                || player.isPassenger()
                || RunViewState.updateFallFlyingState(player)) {
            return;
        }

        RunViewState.ensurePlayer(player);
        runview$savedBodyYaw = player.getYRot();
        runview$savedBodyYawOld = this.yRotO;
        runview$capturingMouseYaw = true;

        // Let vanilla mouse-look update the stored camera angle temporarily.
        player.setYRot(RunViewState.getCameraYaw(player));
    }

    @Inject(method = "turn(DD)V", at = @At("TAIL"), remap = false)
    private void runview$finishIndependentMouseLook(double mouseX, double mouseY, CallbackInfo ci) {
        if (!runview$capturingMouseYaw) {
            return;
        }

        runview$capturingMouseYaw = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (!((Object) this instanceof LocalPlayer player) || minecraft.player != player) {
            return;
        }

        float updatedCameraYaw = player.getYRot();
        RunViewState.setCameraYaw(player, updatedCameraYaw);

        // Restore body rotation so mouse movement only turns the camera.
        player.setYRot(runview$savedBodyYaw);
        this.yRotO = runview$savedBodyYawOld;
    }

    @Inject(method = "absSnapRotationTo(FF)V", at = @At("TAIL"), remap = false)
    private void runview$resyncCameraAfterSnap(float yaw, float pitch, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if ((Object) this instanceof LocalPlayer player
                && minecraft.player == player
                && !RunViewState.updateFallFlyingState(player)) {
            RunViewState.setCameraYaw(player, yaw);
        }
    }
}
