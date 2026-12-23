package dev.zackiboy.amethystfinder.mixin;

import dev.zackiboy.amethystfinder.WorldVisualModules;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies Shadow Client's optional world-colour presets to Minecraft's visual probes. */
@Mixin(EnvironmentAttributeProbe.class)
public abstract class EnvironmentAttributeProbeMixin {
    @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
    private <Value> void amethystfinder$applyVisualPresets(
            EnvironmentAttribute<Value> attribute,
            float partialTick,
            CallbackInfoReturnable<Value> cir) {
        Object override = WorldVisualModules.override(attribute);
        if (override != null) {
            @SuppressWarnings("unchecked")
            Value value = (Value) override;
            cir.setReturnValue(value);
        }
    }
}
