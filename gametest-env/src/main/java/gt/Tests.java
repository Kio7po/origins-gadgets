package gt;

import dev.originsgadgets.effect.ModEffects;
import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.power.ParasolHandler;
import dev.originsgadgets.power.UniversalPowers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class Tests implements FabricGameTest {
    private static PlayerEntity survivalPlayer(TestContext ctx) {
        return ctx.createMockPlayer(GameMode.SURVIVAL);
    }

    private static int cmd(PlayerEntity p, String command) {
        try {
            ServerCommandSource src = p.getServer().getCommandSource().withEntity(p).withSilent();
            return p.getServer().getCommandManager().getDispatcher().execute(command, src);
        } catch (Exception e) {
            throw new RuntimeException("command failed: " + command + " -> " + e.getMessage(), e);
        }
    }

    private static boolean has(PlayerEntity p, String power) {
        try {
            return cmd(p, "power has @s " + power) > 0;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishbowlFillPourEquip(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        BlockPos water = new BlockPos(2, 1, 2);
        ctx.setBlockState(new BlockPos(2, 0, 2), Blocks.STONE);
        ctx.setBlockState(water, Blocks.WATER);
        BlockPos abs = ctx.getAbsolutePos(water);
        p.refreshPositionAndAngles(abs.getX() + 0.5, abs.getY() + 3.0, abs.getZ() + 0.5, 0f, 90f);

        ItemStack bowl = new ItemStack(ModItems.FISHBOWL);
        bowl.setDamage(5);
        p.setStackInHand(Hand.MAIN_HAND, bowl);
        TypedActionResult<ItemStack> r = bowl.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(r.getValue().isOf(ModItems.WATER_FISHBOWL), "fill: expected water fishbowl, got " + r.getValue());
        ctx.assertTrue(r.getValue().getDamage() == 5, "fill: durability must carry over, got " + r.getValue().getDamage());
        ctx.assertTrue(ctx.getBlockState(water).isAir(), "fill: source block should be removed, got " + ctx.getBlockState(water));

        // pour it back: aim at a solid block
        ctx.setBlockState(water, Blocks.STONE);
        ItemStack filled = r.getValue();
        p.setStackInHand(Hand.MAIN_HAND, filled);
        TypedActionResult<ItemStack> r2 = filled.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(r2.getValue().isOf(ModItems.FISHBOWL), "pour: expected empty fishbowl, got " + r2.getValue());
        ctx.assertTrue(r2.getValue().getDamage() == 5, "pour: durability must carry over");
        ctx.assertTrue(ctx.getBlockState(new BlockPos(2, 2, 2)).isOf(Blocks.WATER), "pour: water not placed, got " + ctx.getBlockState(new BlockPos(2, 2, 2)));

        // sneak => equip on head (both empty and filled)
        p.setSneaking(true);
        ItemStack empty = r2.getValue();
        p.setStackInHand(Hand.MAIN_HAND, empty);
        empty.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(p.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.FISHBOWL), "equip empty: head=" + p.getEquippedStack(EquipmentSlot.HEAD));
        p.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
        ItemStack wf = new ItemStack(ModItems.WATER_FISHBOWL);
        p.setStackInHand(Hand.MAIN_HAND, wf);
        wf.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(p.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItems.WATER_FISHBOWL), "equip filled: head=" + p.getEquippedStack(EquipmentSlot.HEAD));
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishbowlCauldron(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        BlockPos pos = new BlockPos(2, 1, 2);
        ctx.setBlockState(pos, Blocks.WATER_CAULDRON.getDefaultState().with(net.minecraft.block.LeveledCauldronBlock.LEVEL, 3));
        ItemStack bowl = new ItemStack(ModItems.FISHBOWL);
        p.setStackInHand(Hand.MAIN_HAND, bowl);
        BlockPos absPos = ctx.getAbsolutePos(pos);
        net.minecraft.block.cauldron.CauldronBehavior fill = net.minecraft.block.cauldron.CauldronBehavior.WATER_CAULDRON_BEHAVIOR.map().get(ModItems.FISHBOWL);
        ctx.assertTrue(fill != null, "no cauldron behavior registered for the empty bowl");
        net.minecraft.util.ItemActionResult res = fill.interact(w.getBlockState(absPos), w, absPos, p, Hand.MAIN_HAND, bowl);
        ctx.assertTrue(p.getMainHandStack().isOf(ModItems.WATER_FISHBOWL), "cauldron fill: hand=" + p.getMainHandStack() + " result=" + res);
        ctx.assertTrue(ctx.getBlockState(pos).isOf(Blocks.CAULDRON), "cauldron should be empty now: " + ctx.getBlockState(pos));
        ItemStack filled = p.getMainHandStack();
        net.minecraft.block.cauldron.CauldronBehavior empty = net.minecraft.block.cauldron.CauldronBehavior.EMPTY_CAULDRON_BEHAVIOR.map().get(ModItems.WATER_FISHBOWL);
        ctx.assertTrue(empty != null, "no cauldron behavior registered for the water bowl");
        res = empty.interact(w.getBlockState(absPos), w, absPos, p, Hand.MAIN_HAND, filled);
        ctx.assertTrue(p.getMainHandStack().isOf(ModItems.FISHBOWL), "cauldron empty: hand=" + p.getMainHandStack() + " result=" + res);
        ctx.assertTrue(ctx.getBlockState(pos).isOf(Blocks.WATER_CAULDRON), "cauldron should be full again: " + ctx.getBlockState(pos));
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishbowlAir(TestContext ctx) {
        PlayerEntity p = survivalPlayer(ctx);
        BlockPos abs = ctx.getAbsolutePos(new BlockPos(2, 1, 2));
        p.refreshPositionAndAngles(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);
        int max = p.getMaxAir();

        p.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.FISHBOWL));
        p.setAir(max);
        for (int i = 0; i < 40; i++) p.baseTick();
        ctx.assertTrue(p.getAir() == max, "empty bowl must not change air, got " + p.getAir());

        p.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.WATER_FISHBOWL));
        p.setAir(max);
        for (int i = 0; i < 40; i++) p.baseTick();
        ctx.assertTrue(p.getAir() < max, "water bowl on a normal player must drain air, got " + p.getAir());

        // merling gills
        cmd(p, "power grant @s origins:water_breathing");
        ctx.assertTrue(has(p, "origins:water_breathing"), "gills not granted");
        p.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.FISHBOWL));
        p.setAir(150);
        for (int i = 0; i < 40; i++) p.baseTick();
        ctx.assertTrue(p.getAir() < 150, "merling without water must lose air on land, got " + p.getAir());
        p.equipStack(EquipmentSlot.HEAD, new ItemStack(ModItems.WATER_FISHBOWL));
        p.setAir(150);
        for (int i = 0; i < 40; i++) p.baseTick();
        ctx.assertTrue(p.getAir() >= 150, "merling with water bowl must not lose air, got " + p.getAir());
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grantAndParasol(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        BlockPos abs = ctx.getAbsolutePos(new BlockPos(2, 1, 2));
        p.refreshPositionAndAngles(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);

        // The test box may have a barrier ceiling: open the sky above the player so rain can fall on them.
        for (int y = 1; y < 40; y++) ctx.setBlockState(new BlockPos(2, y, 2), Blocks.AIR);
        UniversalPowers.grant(p);
        ctx.assertTrue(has(p, "origins_gadgets:parasol_shelter"), "UniversalPowers.grant did not give the parasol power");

        DamageSource water = w.getDamageSources().create(RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of("origins", "hurt_by_water")));
        w.setRainGradient(1.0f);
        w.setThunderGradient(0.0f);
        p.baseTick();
        boolean rainsHere = w.hasRain(p.getBlockPos());
        ctx.assertTrue(rainsHere, "test setup: it should be raining at the player; rainGradient=" + w.getRainGradient(1f) + " pos=" + p.getBlockPos() + " skyVisible=" + w.isSkyVisible(p.getBlockPos()) + " biome=" + w.getBiome(p.getBlockPos()).getKey() + " ");

        p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        ctx.assertTrue(!p.isInvulnerableTo(water), "no parasol: rain damage must apply");
        ItemStack parasol = new ItemStack(ModItems.PARASOL);
        p.setStackInHand(Hand.MAIN_HAND, parasol);
        ctx.assertTrue(p.isInvulnerableTo(water), "parasol in main hand must block rain damage");
        p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        p.setStackInHand(Hand.OFF_HAND, parasol);
        ctx.assertTrue(p.isInvulnerableTo(water), "parasol in off hand must block rain damage");
        DamageSource fire = w.getDamageSources().onFire();
        ctx.assertTrue(!p.isInvulnerableTo(fire), "parasol must not block unrelated damage");

        // wear: only every N ticks and only while sheltering
        p.age = 40;
        ParasolHandler.tickPlayer(p);
        ctx.assertTrue(parasol.getDamage() == 1, "parasol should lose 1 durability, has " + parasol.getDamage());
        p.age = 41;
        ParasolHandler.tickPlayer(p);
        ctx.assertTrue(parasol.getDamage() == 1, "no wear off-interval");
        w.setRainGradient(0.0f);
        p.age = 80;
        ParasolHandler.tickPlayer(p);
        ctx.assertTrue(parasol.getDamage() == 1, "no wear without rain");

        // touching water: the parasol must NOT shelter from water itself
        w.setRainGradient(1.0f);
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.WATER);
        for (int i = 0; i < 3; i++) p.baseTick();
        ctx.assertTrue(p.isTouchingWater(), "test setup: player should be in water");
        ctx.assertTrue(!p.isInvulnerableTo(water), "parasol must not block water damage when touching water");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fishbowlFragile(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        ItemStack bowl = new ItemStack(ModItems.WATER_FISHBOWL);
        p.equipStack(EquipmentSlot.HEAD, bowl);
        p.damage(w.getDamageSources().starve(), 6.0f);
        ctx.assertTrue(bowl.getDamage() == 0, "armor-bypassing damage must not wear the bowl, got " + bowl.getDamage());
        p.timeUntilRegen = 0;
        p.damage(w.getDamageSources().cactus(), 8.0f);
        ctx.assertTrue(bowl.getDamage() == 2, "8 damage -> wear 2, got " + bowl.getDamage());
        p.timeUntilRegen = 0;
        p.damage(w.getDamageSources().cactus(), 1.0f);
        ctx.assertTrue(bowl.getDamage() == 3, "1 damage -> wear 1, got " + bowl.getDamage());
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sunscreen(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        ItemStack s = new ItemStack(ModItems.SUNSCREEN);
        p.setStackInHand(Hand.MAIN_HAND, s);
        ctx.assertTrue(s.getMaxDamage() == 3, "3 uses expected");
        s.finishUsing(w, p);
        ctx.assertTrue(p.hasStatusEffect(ModEffects.SUN_PROTECTION), "effect not applied");
        ctx.assertTrue(p.getStatusEffect(ModEffects.SUN_PROTECTION).getDuration() > 5900, "duration ~6000 ticks expected");
        ctx.assertTrue(s.getDamage() == 1, "one use consumed, damage=" + s.getDamage());
        TypedActionResult<ItemStack> r = s.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(!r.getResult().isAccepted(), "must refuse re-applying while protected");
        p.removeStatusEffect(ModEffects.SUN_PROTECTION);
        s.finishUsing(w, p);
        p.removeStatusEffect(ModEffects.SUN_PROTECTION);
        s.finishUsing(w, p);
        ctx.assertTrue(s.isEmpty(), "third use should consume the tube, damage=" + s.getDamage() + " count=" + s.getCount());
        ctx.complete();
    }
}
