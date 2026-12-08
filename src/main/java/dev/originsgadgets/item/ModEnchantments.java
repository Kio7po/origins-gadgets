package dev.originsgadgets.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

/** Keys of the data-driven enchantments (the definitions are datapack JSON in data/origins_gadgets/enchantment/). */
public final class ModEnchantments {
    /** While an OPEN umbrella with this enchantment is held, falling is slow (descent capped, see OriginsGadgetsClient) and harmless (see UmbrellaHandler.tickSlowFall). */
    public static final ResourceKey<Enchantment> SLOW_FALL = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath("origins_gadgets", "slow_fall"));

    private ModEnchantments() {}
}
