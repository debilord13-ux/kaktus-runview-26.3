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

    @Shadow(remap = false)
    public float xRotO;

    @Unique
    private boolean runview$capturingMouseRotation;
    @Unique
    private float runview$savedBodyYaw;
    @Unique
    private float runview$savedBodyYawOld;
    @Unique
    private float runview$savedBodyPitch;
    @Unique
    private float runview$savedBodyPitchOld;

    @Inject(method = "turn(DD)V", at = @At("HEAD"), remap = false)
    private void runview$beginIndependentMouseLook(double mouseX, double mouseY, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!((Object) this instanceof LocalPlayer player)
                || minecraft.player != player
                || minecraft.getCameraEntity() != player
                || player.isPassenger()
                || !RunViewState.isIndependentCameraActive(player)) {
            return;
        }

        runview$savedBodyYaw = player.getYRot();
        runview$savedBodyYawOld = this.yRotO;
        runview$savedBodyPitch = player.getXRot();
        runview$savedBodyPitchOld = this.xRotO;
        runview$capturingMouseRotation = true;

        // Let vanilla perform mouse sensitivity and pitch clamping on camera rotation.
        player.setYRot(RunViewState.getCameraYaw(player));
        player.setXRot(RunViewState.getCameraPitch(player));
    }

    @Inject(method = "turn(DD)V", at = @At("TAIL"), remap = false)
    private void runview$finishIndependentMouseLook(double mouseX, double mouseY, CallbackInfo ci) {
        if (!runview$capturingMouseRotation) {
            return;
        }

        runview$capturingMouseRotation = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (!((Object) this instanceof LocalPlayer player) || minecraft.player != player) {
            return;
        }

        RunViewState.setCameraYaw(player, player.getYRot());
        RunViewState.setCameraPitch(player, player.getXRot());

        // Restore the rendered body orientation; only the independent camera moved.
        player.setYRot(runview$savedBodyYaw);
        this.yRotO = runview$savedBodyYawOld;
        player.setXRot(runview$savedBodyPitch);
        this.xRotO = runview$savedBodyPitchOld;
    }

    @Inject(method = "absSnapRotationTo(FF)V", at = @At("TAIL"), remap = false)
    private void runview$resyncCameraAfterSnap(float yaw, float pitch, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if ((Object) this instanceof LocalPlayer player
                && minecraft.player == player
                && RunViewState.isIndependentCameraActive(player)) {
            RunViewState.setCameraYaw(player, yaw);
            RunViewState.setCameraPitch(player, pitch);
        }
    }
}
