# Origins Gadgets

Fabric mod for **Minecraft 1.21.1** + **Origins 1.13.0-pre.4** (Apoli 2.12.0-pre.4). It adds three items that interact
with Origins powers.

| Item | What it does |
|---|---|
| **Fishbowl Helmet** (`origins_gadgets:fishbowl`) | Empty. Right-click a water source / waterlogged block (like a bucket), or a full water cauldron, to fill it → **Water-filled Fishbowl Helmet**. |
| **Water-filled Fishbowl Helmet** (`origins_gadgets:water_fishbowl`) | While worn, your head counts as underwater. Normal players lose air and eventually drown exactly as underwater. Entities with Origins' `origins:water_breathing` (Merling) do **not** lose air on land. Right-click a block to pour the water out (like a water bucket); sneak + right-click, or right-click without aiming at a block, to put it on (or use the inventory helmet slot). **Fragile**: 12 durability, and every hit that armor would absorb wears it down by `max(1, damage / 4)` (damage that bypasses armor — drowning, starvation, falling, magic… — does not). Repair with glass. |
| **Parasol** (`origins_gadgets:parasol`) | Hold it in either hand: blocks Origins' `origins:hurt_by_water` damage **caused by rain** (not by touching water). 400 durability, loses 1 every 40 ticks (2 s) while it is actually sheltering you. Repair with leather or phantom membrane. |
| **Sunscreen** (`origins_gadgets:sunscreen`) | 3 uses. Hold right-click (≈1.6 s) to apply the **Sun Protection** effect (5 min): every `apoli:burn` power (Phantom's `burn_in_daylight`, and any custom origin using that power type) stops igniting you. Won't consume a use while you're already protected. |

## Recipes (editable datapack JSON in `data/origins_gadgets/recipe/`)
- Fishbowl: 5 glass in a helmet shape.
- Parasol: 3 leather in a row on top of 2 sticks (vertical).
- Sunscreen: top row 3 phantom membrane; middle `gold ingot, honey bottle, gold ingot`; bottom center glass bottle.

## How it works (so you can change it)
- **Parasol**: the shelter is a normal Apoli power, `data/origins_gadgets/powers/parasol_shelter.json`
  (`apoli:invulnerability` against damage type `origins:hurt_by_water`, only while it rains on you, you are not touching
  water, and a parasol is in a hand). The mod grants it to every player on join/respawn/datapack reload, so it works for
  any origin (vanilla or custom) that takes `origins:hurt_by_water` damage. Edit that JSON to change the rules.
- **Fishbowl**: Java mixins, because vanilla breathing logic can't be expressed in Apoli JSON:
  `LivingEntityMixin` (vanilla air logic treats the head as underwater) and `WaterBreathingPowerTypeMixin`
  (Origins' gills do not drain while the bowl is on).
- **Sunscreen**: effect `origins_gadgets:sun_protection` + `BurnPowerTypeMixin` (skips `apoli:burn` ticks while the effect is active).
- `config/origins_gadgets.json`: `parasolWearIntervalTicks` (40), `sunscreenDurationSeconds` (300). Item durabilities
  are constants in `ModItems` (item components can't be changed server-side only).

## Known limits / design choices
- It depends on **internal classes of Origins/Apoli** (`WaterBreathingPowerType.shouldDrown`, `BurnPowerType.serverTick`,
  the Apoli power API). It was built against exactly Origins `1.13.0-pre.4+mc.1.21.1`; other versions may break.
- The parasol wears down whenever its power is active (rain on you, parasol in hand), even if your origin isn't hurt by rain.
- Sunscreen suppresses *every* `apoli:burn` power while active, not only sun-based ones, and does not extinguish a fire
  that was already burning when you applied it.
- A water fishbowl breaking just breaks; it does not spill water.
- While the water fishbowl is worn, only the air/breathing logic is affected (mining speed, swimming, overlay, etc. are not).

## Neoforge / Connector
Written against Fabric API only and standard Mixins so it should be loadable through Sinytra Connector, **but this was
not tested**.

## Build
```
gradle build        # needs Gradle 8.x (tested 8.14.3) and Java 21; jar in build/libs/
```

## What was actually tested (and what was not)
Tested, against Origins 1.13.0-pre.4 + Fabric API 0.116.19 on a dev **server** (`gametest-env/`, Yarn mappings,
loading the built jar like a player would):
- The mod loads with Origins; all three mixins apply; the power JSON and recipes load without errors.
- 6 Fabric GameTests with a mock player pass: fill/pour/equip the bowl (durability carried over), cauldron fill/empty,
  air behaviour with the bowl (normal player drains, merling gills do not drain, empty bowl does nothing), fragility
  (wear `max(1, dmg/4)`, none for armor-bypassing damage), parasol shelter (main/off hand, not vs. water, not vs. other
  damage) and its wear, `UniversalPowers.grant`, sunscreen (effect, duration, 3 uses, refuses re-application).
- Console test with villagers: a rain-hurt entity with the parasol power but no parasol dies; with the parasol it
  stops taking damage; an `origins:burn_in_daylight` entity burns, the same with Sun Protection does not.

NOT tested: anything on a real client (item models/textures/the fishbowl on the head, GUI icon, effect icon,
animations, tooltips), the real join/respawn event path (only `grant` itself was called), multiplayer sync, Sinytra
Connector/NeoForge, and other Origins versions. The mock player is not a networked `ServerPlayer`.
The dev runtime with Mojang mappings failed to start with Origins (an unrelated remapping problem inside Calio/Apoli),
which is why tests ran in a separate Yarn project (`gametest-env/`, see its `build.gradle`; it needs the jars nested in
Origins/Apoli copied into `libs/` and this mod's jar into `mymod/`).
