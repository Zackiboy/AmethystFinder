package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.LocalIdentityModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Uses a currently-online player's skin for the local player only. */
@Mixin(AbstractClientPlayer.class)
public abstract class LocalSkinMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void shadowclient$localSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        Minecraft client = Minecraft.getInstance();
        if ((Object) this != client.player) return;
        PlayerSkin override = LocalIdentityModules.findSkinOverride((AbstractClientPlayer) (Object) this);
        if (override != null) cir.setReturnValue(override);
    }
}
