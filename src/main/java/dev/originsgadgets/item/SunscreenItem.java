package dev.originsgadgets.item;

import dev.originsgadgets.config.GadgetsConfig;
import dev.originsgadgets.effect.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/** Several-use item: applies the Sun Protection effect to the user. */
public class SunscreenItem extends Item {
    private static final int APPLY_TICKS = 32;

    public SunscreenItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.hasEffect(ModEffects.SUN_PROTECTION)) {
            // Don't waste a use while already protected.
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.origins_gadgets.sunscreen.already_protected"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return APPLY_TICKS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            int ticks = GadgetsConfig.get().sunscreenDurationSeconds * 20;
            entity.addEffect(new MobEffectInstance(ModEffects.SUN_PROTECTION, ticks, 0, false, false, true));
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.2F);
            EquipmentSlot slot = entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            stack.hurtAndBreak(1, entity, slot);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_gadgets.sunscreen.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.origins_gadgets.sunscreen.uses_left", stack.getMaxDamage() - stack.getDamageValue()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
