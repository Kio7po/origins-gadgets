package dev.originsgadgets.power;

import dev.originsgadgets.OriginsGadgets;
import io.github.apace100.apoli.component.PowerHolderComponent;
import io.github.apace100.apoli.power.Power;
import io.github.apace100.apoli.power.PowerManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Grants the data-driven gadget powers (JSON in {@code data/origins_gadgets/powers}) to every player, independently
 * of their origin, so they work for any origin (vanilla Origins or custom) that is hurt by rain.
 */
public final class UniversalPowers {
    public static final ResourceLocation SOURCE = OriginsGadgets.id("universal");
    public static final ResourceLocation UMBRELLA_SHELTER = OriginsGadgets.id("umbrella_shelter");

    private UniversalPowers() {}

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> grant(handler.getPlayer()));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> grant(newPlayer));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                grant(player);
            }
        });
    }

    public static void grant(Player player) {
        PowerHolderComponent.getOptional(player).ifPresent(component -> {
            Power power = PowerManager.getNullable(UMBRELLA_SHELTER);
            if (power == null) {
                OriginsGadgets.LOGGER.warn("Power {} is not loaded (datapack disabled or invalid?); the umbrella will not shelter anyone", UMBRELLA_SHELTER);
            } else if (!component.hasPower(power, SOURCE)) {
                PowerHolderComponent.grantPower(player, power, SOURCE, true);
            }
        });
    }
}
