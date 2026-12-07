package dev.originsgadgets.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.originsgadgets.FishbowlHooks;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Vanilla air logic in {@code baseTick}: the water-filled fishbowl makes the head count as submerged, so
     * normal entities lose air (and eventually drown) exactly as if under water, while entities that can breathe
     * underwater (e.g. merlings) keep/refill their air.
     */
    @ModifyExpressionValue(method = "baseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean origins_gadgets$fishbowlCountsAsWater(boolean original) {
        return original || FishbowlHooks.headInWater((LivingEntity) (Object) this);
    }
}
