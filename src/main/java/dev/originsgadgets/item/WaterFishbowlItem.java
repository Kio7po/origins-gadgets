package dev.originsgadgets.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

/**
 * Fishbowl helmet filled with water. Right click a block to pour the water out (like a water bucket);
 * sneak-click, or click while not aiming at a block, to put it on. While worn, the wearer's head counts as
 * being under water (see {@code FishbowlHooks}).
 */
public class WaterFishbowlItem extends Item implements Equipable {
    public WaterFishbowlItem(Properties properties) {
        super(properties);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Items.GLASS);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_gadgets.water_fishbowl.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                Direction dir = hit.getDirection();
                BlockPos next = pos.relative(dir);
                if (!level.mayInteract(player, pos) || !player.mayUseItemAt(next, dir, stack)) {
                    return InteractionResultHolder.fail(stack);
                }
                BlockState state = level.getBlockState(pos);
                BlockPos target = state.getBlock() instanceof LiquidBlockContainer ? pos : next;
                // Reuse the vanilla water bucket logic: waterlogging, Nether evaporation, sounds, game events.
                BucketItem bucket = (BucketItem) Items.WATER_BUCKET;
                if (bucket.emptyContents(player, level, target, hit)) {
                    if (player instanceof ServerPlayer serverPlayer) {
                        CriteriaTriggers.PLACED_BLOCK.trigger(serverPlayer, target, stack);
                    }
                    player.awardStat(Stats.ITEM_USED.get(this));
                    ItemStack empty = stack.transmuteCopy(ModItems.FISHBOWL, 1);
                    return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, empty), level.isClientSide());
                }
                return InteractionResultHolder.fail(stack);
            }
        }
        return swapWithEquipmentSlot(this, level, player, hand);
    }
}
