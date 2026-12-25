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
        Vec2 originalMove = input.getMoveVector();
        float lengthSquared = originalMove.lengthSquared();

        if (lengthSquared < MOVEMENT_EPSILON_SQUARED) {
            // No movement: let Minecraft own mouse-look and camera interpolation.
            // This also preserves the last body pose in third person.
            RunViewState.deactivateToVanilla(player);
            return;
        }

        // The first movement tick starts from the exact current vanilla view yaw.
        RunViewState.activateIndependentCamera(player);

        float cameraSin = RunViewState.getCameraSin(player);
        float cameraCos = RunViewState.getCameraCos(player);

        // Vec2.x is the left impulse and Vec2.y is the forward impulse.
        // Convert camera-relative local input into a world-space X/Z vector.
        float worldX = originalMove.x * cameraCos - originalMove.y * cameraSin;
        float worldZ = originalMove.x * cameraSin + originalMove.y * cameraCos;

        Input oldInput = input.keyPresses;
        boolean sprintIntent = oldInput.sprint() || player.isSprinting();

        boolean forwardDiagonal = oldInput.forward() && (oldInput.left() || oldInput.right());
        boolean usingShield = player.isUsingItem() && player.getUseItem().is(Items.SHIELD);

        // Keep the body's orientation in water, while still transforming input
        // into body-local axes. This is what preserves genuine backward swimming.
        // Diagonal W+A/W+D and shield use also keep the current model orientation.
        boolean rotateBody = !player.isSwimming()
                && !usingShield
                && !forwardDiagonal
                && (sprintIntent || RunViewState.shouldRotateWhileWalking());

        if (rotateBody) {
            float movementYaw = (float) Math.toDegrees(Math.atan2(-worldX, worldZ));

            // Face travel direction while the camera keeps its independent yaw.
            player.setYRot(movementYaw);
            player.setYHeadRot(movementYaw);
            player.setYBodyRot(movementYaw);

            // Re-express this same world movement as forward input relative to
            // the newly oriented body. Do not overwrite previous yaw fields:
            // the render interpolation needs the previous body orientation.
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

            // Positive X in Vec2 is LEFT in Minecraft's input convention.
            // The old code had these two flags reversed, causing lateral input
            // to disagree with the transformed movement vector.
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
    }
}
