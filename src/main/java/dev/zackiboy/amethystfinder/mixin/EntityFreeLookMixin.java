package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.FreecamModules;
import dev.zackiboy.amethystfinder.FreeLookModules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Routes mouse look to the active detached camera without rotating the player. */
@Mixin(Entity.class)
public abstract class EntityFreeLookMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void shadowclient$freeLookTurn(double yawDelta, double pitchDelta, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if ((Object) this != client.player) return;

        if (FreecamModules.isEnabled()) {
            FreecamModules.applyMouseDelta(yawDelta, pitchDelta);
            ci.cancel();
        } else if (FreeLookModules.isEnabled()) {
            FreeLookModules.applyMouseDelta(yawDelta, pitchDelta);
            ci.cancel();
        }
    }
}
