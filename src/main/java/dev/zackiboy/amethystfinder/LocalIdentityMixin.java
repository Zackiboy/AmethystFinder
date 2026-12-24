package dev.zackiboy.amethystfinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies local-only display aliases and skin overrides to the current client player. */
public final class LocalIdentityMixin {
    private LocalIdentityMixin() {}

    @Mixin(Entity.class)
    public abstract static class DisplayName {
        @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
        private void shadowclient$localDisplayName(CallbackInfoReturnable<Component> cir) {
            Minecraft client = Minecraft.getInstance();
            if ((Object) this instanceof Player && (Object) this == client.player) {
                String nickname = LocalIdentityModules.getNickname();
                if (!nickname.isBlank()) cir.setReturnValue(Component.literal(nickname));
            }
        }
    }

    @Mixin(AbstractClientPlayer.class)
    public abstract static class Skin {
        @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
        private void shadowclient$localSkin(CallbackInfoReturnable<PlayerSkin> cir) {
            Minecraft client = Minecraft.getInstance();
            if ((Object) this != client.player) return;
            PlayerSkin override = LocalIdentityModules.findSkinOverride((AbstractClientPlayer) (Object) this);
            if (override != null) cir.setReturnValue(override);
        }
    }
}
