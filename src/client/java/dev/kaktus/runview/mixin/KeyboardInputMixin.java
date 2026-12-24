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
        if (player == null) {
            return;
        }

        // Elytra flight is handed fully back to vanilla, in both camera modes.
        if (RunViewState.updateFallFlyingState(player)) {
            return;
        }

        if (minecraft.getCameraEntity() != player
                || minecraft.gui.screen() != null
                || player.isPassenger()
                || player.isSwimming()
                || player.isSpectator()) {
            return;
        }

        ClientInput input = (ClientInput) (Object) this;
        Vec2 originalMove = input.getMoveVector();
        float lengthSquared = originalMove.lengthSquared();

        if (lengthSquared < 1.0E-6F) {
            // When stationary, keep the entire player model aligned with the
            // camera. This is shared by first-person and third-person views.
            float cameraYaw = RunViewState.getCameraYaw(player);
            player.setYRot(cameraYaw);
            player.setYHeadRot(cameraYaw);
            player.setYBodyRot(cameraYaw);
            return;
        }

        // Trigonometry is cached when camera yaw changes, not recalculated on
        // every movement tick.
        float sin = RunViewState.getCameraSin(player);
        float cos = RunViewState.getCameraCos(player);

        // Minecraft's local input axes are (left, forward). Convert them to world X/Z.
        float worldX = originalMove.x * cos - originalMove.y * sin;
        float worldZ = originalMove.x * sin + originalMove.y * cos;
        float movementYaw = (float) Math.toDegrees(Math.atan2(-worldX, worldZ));

        // Face the direction of travel, while the camera keeps its independent yaw.
        player.setYRot(movementYaw);
        player.setYHeadRot(movementYaw);
        player.setYBodyRot(movementYaw);

        // Re-express the same world movement as forward input relative to the new body yaw.
        float magnitude = (float) Math.sqrt(lengthSquared);
        ((ClientInputAccessor) this).runview$setMoveVector(new Vec2(0.0F, magnitude));

        Input oldInput = input.keyPresses;
        input.keyPresses = new Input(
                true,
                false,
                false,
                false,
                oldInput.jump(),
                oldInput.shift(),
                oldInput.sprint()
        );
    }
}
