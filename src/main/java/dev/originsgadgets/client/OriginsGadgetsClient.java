package dev.originsgadgets.client;

import dev.originsgadgets.item.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;

public class OriginsGadgetsClient implements ClientModInitializer {
    /** Default water colour; vanilla's water texture is grey and the game tints it with this (biome water colour for blocks). */
    private static final int WATER_TINT = 0xFF3F76E4;

    @Override
    public void onInitializeClient() {
        // Only the water element of the model has tintindex 0.
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> tintIndex == 0 ? WATER_TINT : 0xFFFFFFFF, ModItems.WATER_FISHBOWL);
    }
}
