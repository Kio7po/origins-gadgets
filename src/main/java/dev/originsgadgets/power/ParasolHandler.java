package dev.originsgadgets.power;

import dev.originsgadgets.config.GadgetsConfig;
import dev.originsgadgets.item.ModItems;
import io.github.apace100.apoli.power.PowerReference;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Wears the parasol down, slowly, only while the {@code parasol_shelter} power is actually active for the holder
 * (holding the parasol, rain falling on them, not touching water). The power's JSON is the single source of truth.
 */
public final class ParasolHandler {
    private ParasolHandler() {}

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tickPlayer(player);
            }
        });
    }

    /** One server tick for one player; wear is applied every {@code parasolWearIntervalTicks} ticks. */
    public static void tickPlayer(Player player) {
        int interval = GadgetsConfig.get().parasolWearIntervalTicks;
        if (player.tickCount % interval != 0 || player.isSpectator()) {
            return;
        }
        EquipmentSlot slot;
        ItemStack stack;
        if (player.getMainHandItem().is(ModItems.PARASOL)) {
            slot = EquipmentSlot.MAINHAND;
            stack = player.getMainHandItem();
        } else if (player.getOffhandItem().is(ModItems.PARASOL)) {
            slot = EquipmentSlot.OFFHAND;
            stack = player.getOffhandItem();
        } else {
            return;
        }
        if (PowerReference.of(UniversalPowers.PARASOL_SHELTER).isActive(player)) {
            stack.hurtAndBreak(1, player, slot);
        }
    }
}
