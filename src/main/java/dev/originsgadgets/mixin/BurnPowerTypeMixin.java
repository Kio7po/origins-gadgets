package dev.originsgadgets.mixin;

import dev.originsgadgets.effect.ModEffects;
import io.github.apace100.apoli.power.type.BurnPowerType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BurnPowerType.class)
public abstract class BurnPowerTypeMixin {
    /**
     * Every {@code apoli:burn} power (Origins' phantom "burn_in_daylight" and any custom origin that reuses the type)
     * stops igniting its holder while they have the Sun Protection effect.
     */
    @Inject(method = "serverTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void origins_gadgets$sunscreen(CallbackInfo ci) {
        LivingEntity holder = ((BurnPowerType) (Object) this).getHolder();
        if (holder != null && holder.hasEffect(ModEffects.SUN_PROTECTION)) {
            ci.cancel();
        }
    }
}
