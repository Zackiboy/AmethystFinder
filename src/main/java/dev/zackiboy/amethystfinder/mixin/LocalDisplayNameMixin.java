package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.LocalIdentityModules;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Changes only the local player's client-rendered display name. */
@Mixin(Entity.class)
public abstract class LocalDisplayNameMixin {
    @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
    private void shadowclient$localDisplayName(CallbackInfoReturnable<Component> cir) {
        Minecraft client = Minecraft.getInstance();
        if ((Object) this instanceof Player && (Object) this == client.player) {
            String nickname = LocalIdentityModules.getNickname();
            if (!nickname.isBlank()) cir.setReturnValue(Component.literal(nickname));
        }
    }
}
