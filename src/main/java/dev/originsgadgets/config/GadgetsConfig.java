package dev.originsgadgets.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.originsgadgets.OriginsGadgets;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-side tunables, stored in {@code config/origins_gadgets.json}.
 * Item durabilities are NOT configurable here: they are item components baked in at registration
 * and the client would not see a server-side change.
 */
public final class GadgetsConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** The parasol loses 1 durability every N ticks while it is actually sheltering the holder from rain. */
    public int parasolWearIntervalTicks = 40;
    /** Duration of the Sun Protection effect applied by one use of sunscreen, in seconds. */
    public int sunscreenDurationSeconds = 300;

    private static GadgetsConfig instance = new GadgetsConfig();

    public static GadgetsConfig get() {
        return instance;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(OriginsGadgets.MOD_ID + ".json");
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                GadgetsConfig loaded = GSON.fromJson(reader, GadgetsConfig.class);
                if (loaded != null) {
                    instance = loaded;
                }
            } catch (IOException | RuntimeException e) {
                OriginsGadgets.LOGGER.error("Could not read {}, using defaults", path, e);
            }
        }
        instance.parasolWearIntervalTicks = Math.max(1, instance.parasolWearIntervalTicks);
        instance.sunscreenDurationSeconds = Math.max(1, instance.sunscreenDurationSeconds);
        try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            OriginsGadgets.LOGGER.error("Could not write {}", path, e);
        }
    }
}
