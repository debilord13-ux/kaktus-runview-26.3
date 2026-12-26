package dev.kaktus.runview.mixin;

import dev.kaktus.runview.RunViewState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Makes swimming's vertical look-driven impulse follow the forward/back input:
 * W keeps camera pitch, S reverses it, and A/D do not add vertical steering.
 */
@Mixin(value = Player.class, remap = false)
public abstract class PlayerSwimDirectionMixin {
    @Redirect(
            method = "travel(Lnet/minecraft/world/phys/Vec3;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"
            ),
            remap = false
    )
    private Vec3 runview$scaleSwimLookPitch(Entity entity) {
        Vec3 lookAngle = entity.getLookAngle();
        if (!(entity instanceof LocalPlayer player)
                || Minecraft.getInstance().player != player
                || !player.isSwimming()
                || !RunViewState.isIndependentCameraActive(player)) {
            return lookAngle;
        }

        float forwardFactor = RunViewState.getSwimForwardFactor();
        return new Vec3(lookAngle.x, lookAngle.y * forwardFactor, lookAngle.z);
    }
}
