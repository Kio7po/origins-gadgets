package dev.originsgadgets;

import dev.originsgadgets.item.ModItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class FishbowlHooks {
    private FishbowlHooks() {}

    /** True while the entity wears a water-filled fishbowl: its head is, effectively, under water. */
    public static boolean headInWater(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.WATER_FISHBOWL);
    }

    public static void register() {
        // Fragile: like armor, a hit that armor would absorb wears the bowl down. Damage that bypasses armor
        // (drowning, starvation, magic, falling...) does not, same rule vanilla uses.
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (damageTaken <= 0 || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
                return;
            }
            ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
            if (head.is(ModItems.FISHBOWL) || head.is(ModItems.WATER_FISHBOWL)) {
                head.hurtAndBreak(Math.max(1, (int) (damageTaken / 4.0F)), entity, EquipmentSlot.HEAD);
            }
        });
    }
}
