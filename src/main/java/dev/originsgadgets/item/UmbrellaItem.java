package dev.originsgadgets.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import dev.originsgadgets.config.GadgetsConfig;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;

import java.util.List;

/**
 * Held in either hand, with two states: closed (default) and open. Right-click toggles. Only an OPEN umbrella shelters
 * (the {@code origins_gadgets:umbrella_shelter} power checks {@code {open:1b}} in the item's custom data) and wears down
 * (see {@code UmbrellaHandler}). The state lives in the item's {@code minecraft:custom_data} as the byte {@code open}; the
 * dye colour (from the wool it was crafted with) lives there too, as the string {@code color}.
 */
public class UmbrellaItem extends Item {
    public static final String OPEN_KEY = "open";
    private static final int TOGGLE_COOLDOWN_TICKS = 8;

    /**
     * Vanilla resets the attack cooldown BEFORE it calls {@link #hurtEnemy}, so whether the swing was fully charged is
     * remembered here, from the moment just before the attack (same thread, same call stack).
     */
    private static final ThreadLocal<Boolean> FULL_CHARGE = ThreadLocal.withInitial(() -> false);

    public UmbrellaItem(Properties properties) {
        super(properties);
    }

    public static void registerEvents() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            FULL_CHARGE.set(player.getAttackStrengthScale(0.5F) > 0.9F);
            return InteractionResult.PASS;
        });
    }

    /** Server side, after a successful hit: a fully charged hit of a CLOSED umbrella pushes the target further (no sweep, unlike swords). */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        double extra = GadgetsConfig.get().umbrellaClosedKnockbackExtra;
        if (extra > 0 && FULL_CHARGE.get() && !isOpen(stack)) {
            // knockback() halves the velocity the normal hit already gave (0.4) before adding its own strength, so
            // 0.2 + extra leaves the target moving at 0.4 + extra in total. Same direction as the normal hit's own
            // knockback (away from the attacker), so the two add up.
            target.knockback(0.2 + extra, attacker.getX() - target.getX(), attacker.getZ() - target.getZ());
        }
        FULL_CHARGE.set(false);
        return true; // -> postHurtEnemy below wears it down
    }

    /** Hitting wears the umbrella: 1 closed (like a sword); 2 open, because it is "not the proper use" (like a shovel). */
    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(isOpen(stack) ? 2 : 1, attacker, EquipmentSlot.MAINHAND);
    }

    public static boolean isOpen(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.getUnsafe().getBoolean(OPEN_KEY);
    }

    public static final String COLOR_KEY = "color";

    /** 0 = the original, undyed look; otherwise dye id + 1 (1 = white ... 16 = black). Set by the wool the umbrella was crafted from. */
    public static int colorIndex(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return 0;
        DyeColor dye = DyeColor.byName(data.getUnsafe().getString(COLOR_KEY), null);
        return dye == null ? 0 : dye.getId() + 1;
    }

    public static ItemStack colored(DyeColor dye) {
        ItemStack stack = new ItemStack(ModItems.UMBRELLA);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(COLOR_KEY, dye.getName()));
        return stack;
    }

    /** Wooden-sword melee stats (4 damage, attack speed 1.6): only a CLOSED umbrella has them; an open one hits like a fist. */
    private static final ItemAttributeModifiers CLOSED_MELEE = SwordItem.createAttributes(Tiers.WOOD, 3, -2.4F);

    public static ItemAttributeModifiers closedMelee() {
        return CLOSED_MELEE;
    }

    public static void setOpen(ItemStack stack, boolean open) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean(OPEN_KEY, open));
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, open ? ItemAttributeModifiers.EMPTY : CLOSED_MELEE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean open = !isOpen(stack);
        setOpen(stack, open);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, open ? 1.3F : 0.8F);
        player.getCooldowns().addCooldown(this, TOGGLE_COOLDOWN_TICKS);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Toggling (or wear) only changes components: do not play the "item swapped" re-equip animation. */
    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack originalStack, ItemStack updatedStack) {
        return false;
    }

    @Override
    public int getEnchantmentValue() {
        return 10;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(ItemTags.WOOL) || repairCandidate.is(Items.PHANTOM_MEMBRANE);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.origins_gadgets.umbrella.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(isOpen(stack) ? "item.origins_gadgets.umbrella.open" : "item.origins_gadgets.umbrella.closed").withStyle(ChatFormatting.DARK_GRAY));
    }
}
