package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardInput.class, remap = false)
public abstract class KeyboardInputMixin {
    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void runview$rotateBodyTowardMovement(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (player == null || minecraft.getCameraEntity() != player) {
            return;
        }

        if (RunViewState.updateFallFlyingState(player)) {
            return;
        }

        if (minecraft.gui.screen() != null
                || player.isPassenger()
                || player.isSwimming()
                || player.isSpectator()
                || !RunViewState.isEnabledInCurrentPerspective(player)) {
            return;
        }

        ClientInput input = (ClientInput) (Object) this;
        Vec2 originalMove = input.getMoveVector();
        float lengthSquared = originalMove.lengthSquared();

        if (lengthSquared < 1.0E-6F) {
            // While idle, keep the model aligned with the camera in both view modes.
            float cameraYaw = RunViewState.getCameraYaw(player);
            player.setYRot(cameraYaw);
            player.setYHeadRot(cameraYaw);
            player.setYBodyRot(cameraYaw);
            player.yRotO = cameraYaw;
            player.yHeadRotO = cameraYaw;
            player.yBodyRotO = cameraYaw;
            return;
        }

        float cameraSin = RunViewState.getCameraSin(player);
        float cameraCos = RunViewState.getCameraCos(player);

        // Minecraft's local input axes are (right, forward). Convert them to world X/Z.
        float worldX = originalMove.x * cameraCos - originalMove.y * cameraSin;
        float worldZ = originalMove.x * cameraSin + originalMove.y * cameraCos;

        Input oldInput = input.keyPresses;
        boolean sprintIntent = oldInput.sprint() || player.isSprinting();
        boolean rotateBody = sprintIntent || RunViewState.shouldRotateWhileWalking();

        if (rotateBody) {
            float movementYaw = (float) Math.toDegrees(Math.atan2(-worldX, worldZ));

            // Face the direction of travel, while the camera keeps its independent yaw.
            player.setYRot(movementYaw);
            player.setYHeadRot(movementYaw);
            player.setYBodyRot(movementYaw);

            // Re-express the same world movement as forward input relative to the new body yaw.
            float magnitude = (float) Math.sqrt(lengthSquared);
            ((ClientInputAccessor) this).runview$setMoveVector(new Vec2(0.0F, magnitude));
            input.keyPresses = new Input(
                    true,
                    false,
                    false,
                    false,
                    oldInput.jump(),
                    oldInput.shift(),
                    oldInput.sprint()
            );
        } else {
            // Walking rotation is disabled: preserve the body's yaw, but keep camera-relative movement.
            // Convert the world vector into the player's unchanged body-local axes.
            float bodyRadians = (float) Math.toRadians(player.getYRot());
            float bodySin = (float) Math.sin(bodyRadians);
            float bodyCos = (float) Math.cos(bodyRadians);
            float bodyLocalX = worldX * bodyCos + worldZ * bodySin;
            float bodyLocalForward = -worldX * bodySin + worldZ * bodyCos;
            ((ClientInputAccessor) this).runview$setMoveVector(new Vec2(bodyLocalX, bodyLocalForward));

            // Keep directional input flags consistent with the transformed vector.
            // This lets vanilla animation/state logic see movement relative to the body,
            // not the original camera-relative keys. Preserve all non-directional flags.
            final float directionEpsilon = 1.0E-4F;
            input.keyPresses = new Input(
                    bodyLocalForward > directionEpsilon,
                    bodyLocalForward < -directionEpsilon,
                    bodyLocalX < -directionEpsilon,
                    bodyLocalX > directionEpsilon,
                    oldInput.jump(),
                    oldInput.shift(),
                    oldInput.sprint()
            );
        }
    }
}
