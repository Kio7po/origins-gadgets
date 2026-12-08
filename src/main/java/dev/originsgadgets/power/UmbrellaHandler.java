package dev.originsgadgets.power;

import dev.originsgadgets.config.GadgetsConfig;
import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.item.ModEnchantments;
import dev.originsgadgets.item.UmbrellaItem;
import io.github.apace100.apoli.power.PowerReference;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Wears the umbrella down, slowly, only while the {@code umbrella_shelter} power is actually active for the holder
 * (holding an OPEN umbrella, rain falling on them, not touching water) or while gliding with the Slow Fall enchantment. The power's JSON is the single source of truth.
 */
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class UmbrellaHandler {
    private UmbrellaHandler() {}

    public static void register() {
        UmbrellaItem.registerEvents();
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_Y.remove(handler.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tickPlayer(player);
                tickSlowFall(player);
                recordPosition(player);
            }
        });
    }

    private static boolean isOpenUmbrella(ItemStack stack) {
        return stack.is(ModItems.UMBRELLA) && UmbrellaItem.isOpen(stack);
    }


    /** True if the player holds an OPEN umbrella that carries the Slow Fall enchantment, in either hand. */
    public static boolean hasSlowFallUmbrella(Player player) {
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (isOpenUmbrella(stack) && enchantLevel(player, stack) > 0) {
                return true;
            }
        }
        return false;
    }

    private static int enchantLevel(Player player, ItemStack stack) {
        return EnchantmentHelper.getItemEnchantmentLevel(
                player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.SLOW_FALL), stack);
    }

    /** Server side: where each player was at the end of the previous tick (the server's own {@code yo} is already overwritten by the moves of the incoming packets). */
    private static final Map<UUID, Double> LAST_Y = new HashMap<>();

    /**
     * Falling with an open, Slow-Fall-enchanted umbrella in hand (it also wears the umbrella down, see tickPlayer).
     * Works on the server (compares with the position of the previous tick) and on the client (vanilla {@code yo}).
     */
    public static boolean isGliding(Player player) {
        double previousY = player.level().isClientSide ? player.yo : LAST_Y.getOrDefault(player.getUUID(), player.getY());
        return !player.onGround() && player.getY() < previousY - 1.0E-4 && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isInWater() && !player.isSpectator() && !player.onClimbable()
                && !player.isPassenger() && hasSlowFallUmbrella(player);
    }

    /** Remembers where the player is, for the next tick's {@link #isGliding}. */
    public static void recordPosition(Player player) {
        LAST_Y.put(player.getUUID(), player.getY());
    }

    /**
     * Slow Fall enchantment, server part: while gliding the fall distance is kept at zero, so landing never hurts. No
     * potion effect is involved (a hidden effect still shows up in the inventory screen), and the slow descent itself
     * is simulated by the client, see {@code OriginsGadgetsClient}, because the player's movement is client-side.
     */
    public static void tickSlowFall(Player player) {
        if (isGliding(player)) {
            player.fallDistance = 0.0F;
        }
    }

    /** One server tick for one player; wear is applied every {@code umbrellaWearIntervalTicks} ticks. */
    public static void tickPlayer(Player player) {
        int interval = GadgetsConfig.get().umbrellaWearIntervalTicks;
        if (player.tickCount % interval != 0 || player.isSpectator()) {
            return;
        }
        EquipmentSlot slot;
        ItemStack stack;
        if (isOpenUmbrella(player.getMainHandItem())) {
            slot = EquipmentSlot.MAINHAND;
            stack = player.getMainHandItem();
        } else if (isOpenUmbrella(player.getOffhandItem())) {
            slot = EquipmentSlot.OFFHAND;
            stack = player.getOffhandItem();
        } else {
            return;
        }
        if (PowerReference.of(UniversalPowers.UMBRELLA_SHELTER).isActive(player) || isGliding(player)) {
            stack.hurtAndBreak(1, player, slot);
        }
    }
}
