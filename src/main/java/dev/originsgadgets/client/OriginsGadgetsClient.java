package dev.originsgadgets.client;

import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.item.UmbrellaItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import dev.originsgadgets.power.UmbrellaHandler;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

public class OriginsGadgetsClient implements ClientModInitializer {
    /** Default water colour; vanilla's water texture is grey and the game tints it with this (biome water colour for blocks). */
    private static final int WATER_TINT = 0xFF3F76E4;

    @Override
    public void onInitializeClient() {
        // Only the water element of the model has tintindex 0.
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> tintIndex == 0 ? WATER_TINT : 0xFFFFFFFF, ModItems.WATER_FISHBOWL);
        // model override predicate: 1 when the umbrella is open (see models/item/umbrella.json)
        ItemProperties.register(ModItems.UMBRELLA, ResourceLocation.fromNamespaceAndPath("origins_gadgets", "open"),
                (stack, level, entity, seed) -> UmbrellaItem.isOpen(stack) ? 1.0F : 0.0F);
        // model override predicate: 0 = original look, otherwise (dye id + 1) / 16 (see UmbrellaItem.colorIndex)
        ItemProperties.register(ModItems.UMBRELLA, ResourceLocation.fromNamespaceAndPath("origins_gadgets", "color"),
                (stack, level, entity, seed) -> UmbrellaItem.colorIndex(stack) / 16.0F); // item properties are clamped to 0..1, so index/16 (exact in binary)
        // The player's own movement is simulated by the client, so the Slow Fall umbrella's braking lives here: the descent speed is capped
        // (normal free fall until the cap is reached, which takes about a quarter of a second).
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var player = mc.player;
            if (player != null && UmbrellaHandler.isGliding(player)) {
                var v = player.getDeltaMovement();
                if (v.y < 0) {
                    player.setDeltaMovement(v.x, Math.max(v.y, MAX_GLIDE_FALL_SPEED), v.z);
                }
            }
        });
    }

    /** Maximum descent speed (blocks per tick, = 6 blocks/s; earlier tunings: 2 and 4 blocks/s) while gliding with a Slow Fall umbrella. */
    private static final double MAX_GLIDE_FALL_SPEED = -0.3;
}
