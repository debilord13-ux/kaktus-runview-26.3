package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardInput.class, remap = false)
public abstract class KeyboardInputMixin {
    private static final float DIRECTION_EPSILON = 1.0E-4F;
    private static final float MOVEMENT_EPSILON_SQUARED = 1.0E-6F;

    @Inject(method = "tick()V", at = @At("TAIL"), remap = false)
    private void runview$rotateBodyTowardMovement(CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;

        if (player == null) {
            return;
        }
        if (minecraft.getCameraEntity() != player) {
            RunViewState.stopWithoutRestoring(player);
            return;
        }

        if (RunViewState.updateFallFlyingState(player)) {
            return;
        }

        if (minecraft.gui.screen() != null
                || player.isPassenger()
                || player.isSpectator()
                || !RunViewState.isEnabledInCurrentPerspective(player)) {
            RunViewState.deactivateToVanilla(player);
            return;
        }

        ClientInput input = (ClientInput) (Object) this;
        Input oldInput = input.keyPresses;
        boolean usingShield = player.isUsingItem() && player.getUseItem().is(Items.SHIELD);

        /*
         * Sneaking and item-use slowdowns are already applied by vanilla in
         * LocalPlayer.applyInput(). Leave both the vector and key flags intact
         * in these states so RunView cannot alter the server-visible input.
         */
        if (oldInput.shift() || player.isMovingSlowly() || usingShield) {
            RunViewState.deactivateToVanilla(player);
            return;
        }

        Vec2 originalMove = input.getMoveVector();
        float lengthSquared = originalMove.lengthSquared();

        if (lengthSquared < MOVEMENT_EPSILON_SQUARED) {
            RunViewState.deactivateToVanilla(player);
            return;
        }

        // The first movement tick starts from the exact current vanilla view.
        RunViewState.activateIndependentCamera(player);

        boolean swimming = player.isSwimming();
        float swimForwardFactor = swimming ? originalMove.y : 0.0F;
        RunViewState.setSwimForwardFactor(swimForwardFactor);

        float cameraSin = RunViewState.getCameraSin(player);
        float cameraCos = RunViewState.getCameraCos(player);

        // Vec2.x is the left impulse and Vec2.y is the forward impulse.
        // Convert camera-relative local input into a world-space X/Z vector.
        float worldX = originalMove.x * cameraCos - originalMove.y * cameraSin;
        float worldZ = originalMove.x * cameraSin + originalMove.y * cameraCos;

        boolean sprintIntent = oldInput.sprint() || player.isSprinting();
        boolean rotateBody = sprintIntent || RunViewState.shouldRotateWhileWalking();

        if (rotateBody) {
            float movementYaw = (float) Math.toDegrees(Math.atan2(-worldX, worldZ));

            // Face the actual horizontal travel direction, including in water.
            player.setYRot(movementYaw);
            player.setYHeadRot(movementYaw);
            player.setYBodyRot(movementYaw);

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
            // Preserve the body's yaw and transform world movement into its local axes.
            float bodyRadians = (float) Math.toRadians(player.getYRot());
            float bodySin = (float) Math.sin(bodyRadians);
            float bodyCos = (float) Math.cos(bodyRadians);
            float bodyLocalX = worldX * bodyCos + worldZ * bodySin;
            float bodyLocalForward = -worldX * bodySin + worldZ * bodyCos;

            ((ClientInputAccessor) this).runview$setMoveVector(new Vec2(bodyLocalX, bodyLocalForward));

            input.keyPresses = new Input(
                    bodyLocalForward > DIRECTION_EPSILON,
                    bodyLocalForward < -DIRECTION_EPSILON,
                    bodyLocalX > DIRECTION_EPSILON,
                    bodyLocalX < -DIRECTION_EPSILON,
                    oldInput.jump(),
                    oldInput.shift(),
                    oldInput.sprint()
            );
        }

        // Keep the rendered body pitch aligned with its swimming direction.
        // W follows camera pitch; S reverses it; A/D alone remain horizontal.
        float cameraPitch = RunViewState.getCameraPitch(player);
        float bodyPitch = swimming ? cameraPitch * swimForwardFactor : cameraPitch;
        player.setXRot(Math.max(-90.0F, Math.min(90.0F, bodyPitch)));
    }
}
