package gt;

import dev.originsgadgets.effect.ModEffects;
import dev.originsgadgets.item.ModEnchantments;
import dev.originsgadgets.item.ModItems;
import dev.originsgadgets.item.UmbrellaItem;
import dev.originsgadgets.power.UmbrellaHandler;
import dev.originsgadgets.power.UniversalPowers;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffects;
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
    public void grantAndUmbrella(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        BlockPos abs = ctx.getAbsolutePos(new BlockPos(2, 1, 2));
        p.refreshPositionAndAngles(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0f, 0f);

        // The test box may have a barrier ceiling: open the sky above the player so rain can fall on them.
        for (int y = 1; y < 40; y++) ctx.setBlockState(new BlockPos(2, y, 2), Blocks.AIR);
        UniversalPowers.grant(p);
        ctx.assertTrue(has(p, "origins_gadgets:umbrella_shelter"), "UniversalPowers.grant did not give the umbrella power");

        DamageSource water = w.getDamageSources().create(RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of("origins", "hurt_by_water")));
        w.setRainGradient(1.0f);
        w.setThunderGradient(0.0f);
        p.baseTick();
        boolean rainsHere = w.hasRain(p.getBlockPos());
        ctx.assertTrue(rainsHere, "test setup: it should be raining at the player; rainGradient=" + w.getRainGradient(1f) + " pos=" + p.getBlockPos() + " skyVisible=" + w.isSkyVisible(p.getBlockPos()) + " biome=" + w.getBiome(p.getBlockPos()).getKey() + " ");

        p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        ctx.assertTrue(!p.isInvulnerableTo(water), "no umbrella: rain damage must apply");
        ItemStack umbrella = new ItemStack(ModItems.UMBRELLA);
        ctx.assertTrue(!UmbrellaItem.isOpen(umbrella), "a new umbrella is closed");
        p.setStackInHand(Hand.MAIN_HAND, umbrella);
        ctx.assertTrue(!p.isInvulnerableTo(water), "CLOSED umbrella must not block rain damage");
        // right click toggles the state
        ModItems.UMBRELLA.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(UmbrellaItem.isOpen(umbrella), "use() must open the umbrella");
        ModItems.UMBRELLA.use(w, p, Hand.MAIN_HAND);
        ctx.assertTrue(!UmbrellaItem.isOpen(umbrella), "use() again must close it");
        UmbrellaItem.setOpen(umbrella, true);
        ctx.assertTrue(p.isInvulnerableTo(water), "OPEN umbrella in main hand must block rain damage");
        p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        p.setStackInHand(Hand.OFF_HAND, umbrella);
        ctx.assertTrue(p.isInvulnerableTo(water), "umbrella in off hand must block rain damage");
        DamageSource fire = w.getDamageSources().onFire();
        ctx.assertTrue(!p.isInvulnerableTo(fire), "umbrella must not block unrelated damage");

        // a closed umbrella does not wear
        UmbrellaItem.setOpen(umbrella, false);
        p.age = 120;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(umbrella.getDamage() == 0, "closed umbrella must not wear, has " + umbrella.getDamage());
        UmbrellaItem.setOpen(umbrella, true);
        // wear: only every N ticks and only while sheltering
        p.age = 40;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(umbrella.getDamage() == 1, "umbrella should lose 1 durability, has " + umbrella.getDamage());
        p.age = 41;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(umbrella.getDamage() == 1, "no wear off-interval");
        w.setRainGradient(0.0f);
        p.age = 80;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(umbrella.getDamage() == 1, "no wear without rain");

        // touching water: the umbrella must NOT shelter from water itself
        w.setRainGradient(1.0f);
        ctx.setBlockState(new BlockPos(2, 1, 2), Blocks.WATER);
        for (int i = 0; i < 3; i++) p.baseTick();
        ctx.assertTrue(p.isTouchingWater(), "test setup: player should be in water");
        ctx.assertTrue(!p.isInvulnerableTo(water), "umbrella must not block water damage when touching water");
        ctx.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void umbrellaSlowFall(TestContext ctx) {
        ServerWorld w = ctx.getWorld();
        PlayerEntity p = survivalPlayer(ctx);
        var entry = w.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(ModEnchantments.SLOW_FALL).orElseThrow();
        ItemStack plain = new ItemStack(ModItems.UMBRELLA);
        ItemStack ench = new ItemStack(ModItems.UMBRELLA);
        EnchantmentHelper.apply(ench, b -> b.add(entry, 1));
        ctx.assertTrue(EnchantmentHelper.getLevel(entry, ench) == 1, "enchantment must apply to the umbrella");
        p.setOnGround(false);
        // "was higher at the end of the previous tick" -> it is falling now
        UmbrellaHandler.recordPosition(p);
        p.setPosition(p.getX(), p.getY() - 0.5, p.getZ());
        p.fallDistance = 4.0f;
        // closed + enchanted: nothing
        p.setStackInHand(Hand.MAIN_HAND, ench);
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.fallDistance == 4.0f, "closed umbrella must not cancel the fall");
        // open + enchanted: gliding -> fall distance kept at 0 (no fall damage), and NO potion effect of any kind
        UmbrellaItem.setOpen(ench, true);
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.fallDistance == 0.0f, "open enchanted umbrella must cancel the fall distance while falling");
        ctx.assertTrue(p.getStatusEffects().isEmpty(), "gliding must not add any (even hidden) status effect: " + p.getStatusEffects());
        // gliding wears the umbrella down, slowly (once per interval)
        ctx.assertTrue(ench.getDamage() == 0, "no wear yet");
        p.age = 40;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(ench.getDamage() == 1, "gliding must wear the umbrella down, has " + ench.getDamage());
        p.age = 41;
        UmbrellaHandler.tickPlayer(p);
        ctx.assertTrue(ench.getDamage() == 1, "no wear off-interval while gliding");
        // on the ground: nothing is cancelled
        p.setOnGround(true);
        p.fallDistance = 3.0f;
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.fallDistance == 3.0f, "on the ground the fall distance is untouched");
        // not descending (rising or still): not gliding
        p.setOnGround(false);
        UmbrellaHandler.recordPosition(p);
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.fallDistance == 3.0f, "not descending -> not gliding");
        // open but not enchanted: nothing
        p.setPosition(p.getX(), p.getY() - 0.5, p.getZ());
        UmbrellaItem.setOpen(plain, true);
        p.setStackInHand(Hand.MAIN_HAND, plain);
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.fallDistance == 3.0f, "open umbrella without the enchantment must not cancel the fall");
        // a real (visible) slow falling effect is never touched
        p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(StatusEffects.SLOW_FALLING, 600));
        p.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        UmbrellaHandler.tickSlowFall(p);
        ctx.assertTrue(p.hasStatusEffect(StatusEffects.SLOW_FALLING), "a normal slow falling effect must be left alone");
        ctx.complete();
    }


    @GameTest(templateName = EMPTY_STRUCTURE)
    public void umbrellaMelee(TestContext ctx) {
        // static stats: 3 damage modifier (+1 base = 4, like a wooden sword) and attack speed -2.4
        var mods = new ItemStack(ModItems.UMBRELLA).get(net.minecraft.component.DataComponentTypes.ATTRIBUTE_MODIFIERS);
        double dmg = 0, spd = 0;
        for (var e : mods.modifiers()) {
            if (e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_DAMAGE)) dmg = e.modifier().value();
            if (e.attribute().equals(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ATTACK_SPEED)) spd = e.modifier().value();
        }
        if (dmg != 3.0 || Math.abs(spd + 2.4) > 1e-6) throw new RuntimeException("stats " + dmg + " / " + spd);

        ItemStack openU = new ItemStack(ModItems.UMBRELLA);
        UmbrellaItem.setOpen(openU, true);
        double[] charged = hit(ctx, new ItemStack(ModItems.UMBRELLA), true);
        double[] uncharged = hit(ctx, new ItemStack(ModItems.UMBRELLA), false);
        double[] sword = hit(ctx, new ItemStack(net.minecraft.item.Items.WOODEN_SWORD), true);
        double[] open = hit(ctx, openU, true);
        double[] fist = hit(ctx, ItemStack.EMPTY, true);
        System.out.println("MELEE closed(dmg/kb/wear)=" + java.util.Arrays.toString(charged) + " uncharged=" + java.util.Arrays.toString(uncharged)
            + " sword=" + java.util.Arrays.toString(sword) + " open=" + java.util.Arrays.toString(open) + " fist=" + java.util.Arrays.toString(fist));
        if (Math.abs(charged[0] - sword[0]) > 1e-3) throw new RuntimeException("closed damage differs from wooden sword");
        double extra = charged[1] - sword[1];
        if (extra < 0.2 || extra > 0.32) throw new RuntimeException("closed charged kb extra should be ~0.27, got " + extra);
        if (Math.abs(uncharged[1] - sword[1]) > 1e-3) throw new RuntimeException("uncharged umbrella kb should equal normal");
        if (Math.abs(open[0] - fist[0]) > 1e-3) throw new RuntimeException("open umbrella should hit like a fist: " + open[0] + " vs " + fist[0]);
        if (Math.abs(open[1] - sword[1]) > 1e-3) throw new RuntimeException("open umbrella must have normal knockback");
        if (charged[2] != 1 || sword[2] != 1) throw new RuntimeException("closed hit wear should be 1: " + charged[2]);
        if (open[2] != 2) throw new RuntimeException("open hit wear should be 2: " + open[2]);
        ctx.complete();
    }

    /** Returns {damage dealt, horizontal speed given to a zombie, durability lost}. */
    private static double[] hit(TestContext ctx, ItemStack weapon, boolean waitCharge) {
        PlayerEntity p = survivalPlayer(ctx);
        p.setStackInHand(Hand.MAIN_HAND, weapon);
        p.setYaw(0);
        var z = ctx.spawnEntity(net.minecraft.entity.EntityType.COW, new BlockPos(2, 2, 2));
        z.setAiDisabled(true);
        if (waitCharge) { for (int i = 0; i < 30; i++) p.tick(); }
        float before = z.getHealth();
        int dmgBefore = weapon.getDamage();
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.invoker().interact(p, p.getWorld(), Hand.MAIN_HAND, z, null);
        z.setVelocity(0, 0, 0);
        p.attack(z);
        var v = z.getVelocity();
        double kb = Math.sqrt(v.x * v.x + v.z * v.z);
        z.discard();
        return new double[]{before - z.getHealth(), kb, weapon.getDamage() - dmgBefore};
    }


    @GameTest(templateName = EMPTY_STRUCTURE)
    public void umbrellaWoolRecipes(TestContext ctx) {
        var world = ctx.getWorld();
        var rm = world.getRecipeManager();
        for (net.minecraft.util.DyeColor dye : net.minecraft.util.DyeColor.values()) {
            var wool = new ItemStack(net.minecraft.registry.Registries.ITEM.get(Identifier.of("minecraft", dye.getName() + "_wool")));
            var stick = new ItemStack(net.minecraft.item.Items.STICK);
            var input = net.minecraft.recipe.input.CraftingRecipeInput.create(3, 3, java.util.List.of(
                wool, wool.copy(), wool.copy(), ItemStack.EMPTY, stick, ItemStack.EMPTY, ItemStack.EMPTY, stick.copy(), ItemStack.EMPTY));
            var match = rm.getFirstMatch(net.minecraft.recipe.RecipeType.CRAFTING, input, world);
            if (match.isEmpty()) throw new RuntimeException("no recipe for " + dye);
            ItemStack out = match.get().value().craft(input, world.getRegistryManager());
            if (!out.isOf(ModItems.UMBRELLA) || UmbrellaItem.colorIndex(out) != dye.getId() + 1)
                throw new RuntimeException("wrong result for " + dye + ": " + out);
            if (UmbrellaItem.isOpen(out)) throw new RuntimeException("crafted umbrella must be closed");
        }
        // mixed wool must not craft anything
        var red = new ItemStack(net.minecraft.item.Items.RED_WOOL); var blue = new ItemStack(net.minecraft.item.Items.BLUE_WOOL);
        var stick = new ItemStack(net.minecraft.item.Items.STICK);
        var mixed = net.minecraft.recipe.input.CraftingRecipeInput.create(3, 3, java.util.List.of(
            red, blue, red.copy(), ItemStack.EMPTY, stick, ItemStack.EMPTY, ItemStack.EMPTY, stick.copy(), ItemStack.EMPTY));
        if (rm.getFirstMatch(net.minecraft.recipe.RecipeType.CRAFTING, mixed, world).isPresent()) throw new RuntimeException("mixed wool crafted");
        // opening keeps the colour
        ItemStack u = UmbrellaItem.colored(net.minecraft.util.DyeColor.RED);
        UmbrellaItem.setOpen(u, true);
        if (UmbrellaItem.colorIndex(u) != net.minecraft.util.DyeColor.RED.getId() + 1 || !UmbrellaItem.isOpen(u)) throw new RuntimeException("open lost colour");
        ctx.complete();
    }


    @GameTest(templateName = EMPTY_STRUCTURE)
    public void umbrellaEnchantingTable(TestContext ctx) {
        var world = ctx.getWorld();
        var reg = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        var entry = reg.getEntry(ModEnchantments.SLOW_FALL).orElseThrow();
        var pool = reg.getEntryList(net.minecraft.registry.tag.EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow();
        ctx.assertTrue(pool.contains(entry), "slow fall must be in the in_enchanting_table tag");
        var rnd = net.minecraft.util.math.random.Random.create(1234);
        // the table offers 3 slots whose levels (the button costs) are 1..30 depending on the bookshelves
        for (int level : new int[]{1, 2, 3, 5, 8, 10, 15, 20, 25, 30}) {
            int hits = 0;
            for (int i = 0; i < 50; i++) {
                var list = EnchantmentHelper.generateEnchantments(rnd, new ItemStack(ModItems.UMBRELLA), level, pool.stream().map(e -> (net.minecraft.registry.entry.RegistryEntry<net.minecraft.enchantment.Enchantment>) e));
                for (var e : list) if (e.enchantment.equals(entry)) hits++;
            }
            System.out.println("TABLE level " + level + " -> slow fall offered in " + hits + "/50");
            ctx.assertTrue(hits == 50, "slow fall must always be offered at table level " + level + " (" + hits + "/50)");
        }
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
        ctx.assertTrue(p.getStatusEffect(ModEffects.SUN_PROTECTION).getDuration() > 9500, "duration ~9600 ticks expected");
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
