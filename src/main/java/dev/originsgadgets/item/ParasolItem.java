package dev.originsgadgets.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Held in either hand. The shelter itself is the {@code origins_gadgets:parasol_shelter} power; wear is in {@code ParasolHandler}. */
public class ParasolItem extends Item {
    public ParasolItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Items.LEATHER) || repairCandidate.is(Items.PHANTOM_MEMBRANE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_gadgets.parasol.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
