package dev.originsgadgets;

import dev.originsgadgets.config.GadgetsConfig;
import dev.originsgadgets.effect.ModEffects;
import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.power.UmbrellaHandler;
import dev.originsgadgets.power.UniversalPowers;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class OriginsGadgets implements ModInitializer {
    public static final String MOD_ID = "origins_gadgets";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        GadgetsConfig.load();
        ModEffects.register();
        ModItems.register();
        UmbrellaHandler.register();
        FishbowlHooks.register();
        UniversalPowers.register();
    }
}
