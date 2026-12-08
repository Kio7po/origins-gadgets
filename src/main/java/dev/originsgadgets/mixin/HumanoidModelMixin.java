package dev.originsgadgets.mixin;

import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.item.UmbrellaItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client only. While an OPEN umbrella is held, the arm holding it is raised forward so the item (whose model "up" then points
 * to the sky) sits with its canopy above the head.
 *
 * The pose is set right BEFORE vanilla's setupAttackAnimation runs, so the vanilla swing (body twist, arm offsets,
 * sway) is applied on top of the raised pose exactly as it would be on the normal pose, instead of being replaced.
 * PlayerModel copies the arm pose to the sleeves afterwards.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/HumanoidModel;setupAttackAnimation(Lnet/minecraft/world/entity/LivingEntity;F)V"))
    private void origins_gadgets$raiseArmWithUmbrella(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        boolean mainIsRight = entity.getMainArm() == HumanoidArm.RIGHT;
        if (isUmbrella(entity.getMainHandItem())) {
            origins_gadgets$raise(mainIsRight ? this.rightArm : this.leftArm);
        }
        if (isUmbrella(entity.getOffhandItem())) {
            origins_gadgets$raise(mainIsRight ? this.leftArm : this.rightArm);
        }
    }

    @Unique
    private static boolean isUmbrella(ItemStack stack) {
        return stack.is(ModItems.UMBRELLA) && UmbrellaItem.isOpen(stack);
    }

    @Unique
    private static void origins_gadgets$raise(ModelPart arm) {
        arm.xRot = -1.67F; // a bit more than 90 degrees: straight forward and slightly up
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
    }
}
