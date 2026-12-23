package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.FreecamModules;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies the freecam offset after vanilla positions the camera on the player. */
@Mixin(Camera.class)
public abstract class CameraFreecamMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Inject(method = "setup", at = @At("TAIL"))
    private void amethystfinder$applyFreecam(Level level, Entity entity,
                                              boolean thirdPerson, boolean mirror,
                                              float partialTick, CallbackInfo ci) {
        if (!FreecamModules.isEnabled() || Minecraft.getInstance().player == null) return;
        var camera = (Camera) (Object) this;
        var base = camera.position();
        var offset = FreecamModules.getOffset();
        setPosition(base.x + offset.x, base.y + offset.y, base.z + offset.z);
    }
}
