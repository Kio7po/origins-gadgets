package dev.originsgadgets.effect;

import dev.originsgadgets.OriginsGadgets;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

public final class ModEffects {
    public static Holder<MobEffect> SUN_PROTECTION;

    private ModEffects() {}

    public static void register() {
        SUN_PROTECTION = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, OriginsGadgets.id("sun_protection"),
                new SunProtectionEffect(MobEffectCategory.BENEFICIAL, 0xFFD54A));
    }

    /** Pure marker effect: the behaviour lives in {@code BurnPowerTypeMixin}. */
    static final class SunProtectionEffect extends MobEffect {
        SunProtectionEffect(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
