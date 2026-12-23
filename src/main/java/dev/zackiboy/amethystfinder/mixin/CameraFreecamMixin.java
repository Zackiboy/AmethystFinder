package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.FreecamModules;
import dev.zackiboy.amethystfinder.FreeLookModules;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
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

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    private boolean detached;

    @Inject(method = "setup", at = @At("TAIL"))
    private void amethystfinder$applyFreecam(Level level, Entity entity,
                                              boolean thirdPerson, boolean mirror,
                                              float partialTick, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;

        if (FreeLookModules.isEnabled() && entity == client.player) {
            float yaw = FreeLookModules.getCameraYaw();
            float pitch = FreeLookModules.getCameraPitch();
            setRotation(yaw, pitch);
            detached = true;

            var eye = entity.getEyePosition(partialTick);
            var look = entity.calculateViewVector(pitch, yaw);
            var desired = eye.subtract(look.scale(FreeLookModules.getDistance()));
            if (!FreeLookModules.isThroughWalls()) {
                BlockHitResult hit = level.clip(new ClipContext(
                        eye, desired, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, entity));
                if (hit.getType() == HitResult.Type.BLOCK) {
                    desired = hit.getLocation().add(look.scale(0.18));
                }
            }
            setPosition(desired.x, desired.y, desired.z);
            return;
        }

        if (!FreecamModules.isEnabled()) return;
        setRotation(FreecamModules.getCameraYaw(), FreecamModules.getCameraPitch());
        detached = true;
        var base = entity.getEyePosition(partialTick);
        var offset = FreecamModules.getOffset();
        setPosition(base.x + offset.x, base.y + offset.y, base.z + offset.z);
    }
}
