package dev.originsgadgets.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.originsgadgets.FishbowlHooks;
import io.github.apace100.origins.power.type.WaterBreathingPowerType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WaterBreathingPowerType.class)
public abstract class WaterBreathingPowerTypeMixin {
    /**
     * Origins' merling gills drain air whenever the entity is not under water. A water-filled fishbowl means the
     * head IS in water, so the gills must not drain.
     */
    @ModifyReturnValue(method = "shouldDrown", at = @At("RETURN"), remap = false)
    private static boolean origins_gadgets$noDrainInsideFishbowl(boolean original, LivingEntity entity) {
        return original && !FishbowlHooks.headInWater(entity);
    }
}
