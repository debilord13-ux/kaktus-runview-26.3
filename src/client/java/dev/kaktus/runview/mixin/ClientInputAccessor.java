package dev.kaktus.runview.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ClientInput.class, remap = false)
public interface ClientInputAccessor {
    @Accessor(value = "moveVector", remap = false)
    void runview$setMoveVector(Vec2 moveVector);
}
