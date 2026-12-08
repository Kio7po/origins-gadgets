package dev.originsgadgets.item;

import dev.originsgadgets.OriginsGadgets;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

public final class ModItems {
    /** Fragile on purpose: roughly a leather helmet's worth of hits is far too much for a glass bowl. */
    public static final int FISHBOWL_DURABILITY = 12;
    public static final int UMBRELLA_DURABILITY = 400;
    public static final int SUNSCREEN_USES = 3;

    public static Item FISHBOWL;
    public static Item WATER_FISHBOWL;
    public static Item UMBRELLA;
    public static Item SUNSCREEN;

    private ModItems() {}

    private static <T extends Item> T register(String name, T item) {
        return Registry.register(BuiltInRegistries.ITEM, OriginsGadgets.id(name), item);
    }

    public static void register() {
        FISHBOWL = register("fishbowl", new FishbowlItem(new Item.Properties().durability(FISHBOWL_DURABILITY)));
        WATER_FISHBOWL = register("water_fishbowl", new WaterFishbowlItem(new Item.Properties().durability(FISHBOWL_DURABILITY)));
        UMBRELLA = register("umbrella", new UmbrellaItem(new Item.Properties().durability(UMBRELLA_DURABILITY)
                // same melee stats as a wooden sword: 4 damage (1 base + 3), attack speed 1.6
                .attributes(UmbrellaItem.closedMelee())));
        SUNSCREEN = register("sunscreen", new SunscreenItem(new Item.Properties().durability(SUNSCREEN_USES)));

        CreativeModeTab tab = FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.origins_gadgets"))
                .icon(() -> new ItemStack(UMBRELLA))
                .displayItems((params, output) -> {
                    output.accept(FISHBOWL);
                    output.accept(WATER_FISHBOWL);
                    output.accept(UMBRELLA);
                    for (net.minecraft.world.item.DyeColor dye : net.minecraft.world.item.DyeColor.values()) {
                        output.accept(UmbrellaItem.colored(dye));
                    }
                    output.accept(SUNSCREEN);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, OriginsGadgets.id("main"), tab);

        registerCauldronInteractions();
    }

    /** Same behaviour as buckets: a full water cauldron fills an empty fishbowl, a water fishbowl fills an empty/partial cauldron. */
    private static void registerCauldronInteractions() {
        CauldronInteraction fill = (state, level, pos, player, hand, stack) -> {
            if (!state.is(Blocks.WATER_CAULDRON) || state.getValue(LayeredCauldronBlock.LEVEL) != 3) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                ItemStack filled = stack.transmuteCopy(WATER_FISHBOWL, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, filled));
                player.awardStat(Stats.USE_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        };
        CauldronInteraction.WATER.map().put(FISHBOWL, fill);

        CauldronInteraction empty = (state, level, pos, player, hand, stack) -> {
            if (state.is(Blocks.WATER_CAULDRON) && state.getValue(LayeredCauldronBlock.LEVEL) == 3) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                ItemStack emptied = stack.transmuteCopy(FISHBOWL, 1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, emptied));
                player.awardStat(Stats.FILL_CAULDRON);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
                level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(null, GameEvent.FLUID_PLACE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        };
        CauldronInteraction.EMPTY.map().put(WATER_FISHBOWL, empty);
        CauldronInteraction.WATER.map().put(WATER_FISHBOWL, empty);
    }
}
