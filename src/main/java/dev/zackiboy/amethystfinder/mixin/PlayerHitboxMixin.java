package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.HitboxModules;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Expands only other player entities' client-side selection boxes. */
@Mixin(Entity.class)
public abstract class PlayerHitboxMixin {
    @Inject(method = "getBoundingBox", at = @At("RETURN"), cancellable = true)
    private void amethystfinder$expandPlayerBox(CallbackInfoReturnable<AABB> cir) {
        if (!HitboxModules.isEnabled()) return;
        Entity entity = (Entity) (Object) this;
        if (entity instanceof Player player && player != Minecraft.getInstance().player
                && player.isAlive() && !player.isSpectator()) {
            cir.setReturnValue(cir.getReturnValue().inflate(HitboxModules.getExpansion()));
        }
    }
}
