package dev.originsgadgets.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Empty fishbowl helmet. Behaves like an empty bucket (right click a water source / waterlogged block to
 * fill it) and, otherwise (sneaking, or not aiming at water), is put on the head like a pumpkin.
 */
public class FishbowlItem extends Item implements Equipable {
    public FishbowlItem(Properties properties) {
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = hit.getBlockPos();
                Direction dir = hit.getDirection();
                if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(dir), dir, stack)) {
                    return InteractionResultHolder.fail(stack);
                }
                BlockState state = level.getBlockState(pos);
                if (state.getFluidState().is(FluidTags.WATER) && state.getBlock() instanceof BucketPickup pickup) {
                    ItemStack picked = pickup.pickupBlock(player, level, pos, state);
                    if (!picked.isEmpty()) {
                        player.awardStat(Stats.ITEM_USED.get(this));
                        pickup.getPickupSound().ifPresent(sound -> player.playSound(sound, 1.0F, 1.0F));
                        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                        ItemStack filled = stack.transmuteCopy(ModItems.WATER_FISHBOWL, 1);
                        return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack, player, filled), level.isClientSide());
                    }
                }
            }
        }
        return swapWithEquipmentSlot(this, level, player, hand);
    }
}
