package dev.originsgadgets.mixin;

import dev.originsgadgets.item.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client only. While a parasol is held, the arm holding it is raised forward so the item (whose model "up" then points
 * to the sky) sits with its canopy above the head. Runs at the end of setupAnim so it wins over swing/idle animations;
 * PlayerModel copies the arm pose to the sleeves afterwards.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void origins_gadgets$raiseArmWithParasol(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        boolean mainIsRight = entity.getMainArm() == HumanoidArm.RIGHT;
        if (entity.getMainHandItem().is(ModItems.PARASOL)) {
            origins_gadgets$raise(mainIsRight ? this.rightArm : this.leftArm);
        }
        if (entity.getOffhandItem().is(ModItems.PARASOL)) {
            origins_gadgets$raise(mainIsRight ? this.leftArm : this.rightArm);
        }
    }

    @Unique
    private static void origins_gadgets$raise(ModelPart arm) {
        arm.xRot = -1.67F; // a bit more than 90 degrees: straight forward and slightly up
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
    }
}
