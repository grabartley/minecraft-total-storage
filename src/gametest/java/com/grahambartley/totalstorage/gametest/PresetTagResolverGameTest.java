package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.tag.PresetTag;
import com.grahambartley.totalstorage.tag.PresetTagResolver;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;

public final class PresetTagResolverGameTest implements FabricGameTest {
  private static final String BATCH = "preset-tags";
  private static final int TICK_LIMIT = 100;

  private static final List<Expectation> EXPECTATIONS =
      List.of(
          new Expectation(Items.OAK_PLANKS, PresetTag.WOOD),
          new Expectation(Items.OAK_PLANKS, PresetTag.BUILDING_BLOCKS),
          new Expectation(Items.OAK_LOG, PresetTag.WOOD),
          new Expectation(Items.STONE, PresetTag.STONE),
          new Expectation(Items.STONE, PresetTag.BUILDING_BLOCKS),
          new Expectation(Items.DEEPSLATE_BRICKS, PresetTag.STONE),
          new Expectation(Items.IRON_INGOT, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.DIAMOND, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.RAW_GOLD, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.DIAMOND_PICKAXE, PresetTag.TOOLS),
          new Expectation(Items.SHEARS, PresetTag.TOOLS),
          new Expectation(Items.DIAMOND_SWORD, PresetTag.WEAPONS_AND_ARMOUR),
          new Expectation(Items.BOW, PresetTag.WEAPONS_AND_ARMOUR),
          new Expectation(Items.IRON_CHESTPLATE, PresetTag.WEAPONS_AND_ARMOUR),
          new Expectation(Items.COOKED_BEEF, PresetTag.FOOD),
          new Expectation(Items.GOLDEN_APPLE, PresetTag.FOOD),
          new Expectation(Items.REDSTONE, PresetTag.REDSTONE),
          new Expectation(Items.PISTON, PresetTag.REDSTONE),
          new Expectation(Items.POWERED_RAIL, PresetTag.REDSTONE),
          new Expectation(Items.WHITE_WOOL, PresetTag.DECORATION),
          new Expectation(Items.WHITE_BED, PresetTag.DECORATION),
          new Expectation(Items.PAINTING, PresetTag.DECORATION),
          new Expectation(Items.OAK_SAPLING, PresetTag.NATURE),
          new Expectation(Items.WHEAT_SEEDS, PresetTag.NATURE),
          new Expectation(Items.OAK_LEAVES, PresetTag.NATURE),
          new Expectation(Items.BONE, PresetTag.MOB_DROPS),
          new Expectation(Items.GUNPOWDER, PresetTag.MOB_DROPS),
          new Expectation(Items.NETHER_WART, PresetTag.BREWING),
          new Expectation(Items.POTION, PresetTag.BREWING),
          new Expectation(Items.GLASS_BOTTLE, PresetTag.BREWING));

  private static final List<Expectation> CONVENTION_ONLY =
      List.of(
          new Expectation(Items.COPPER_INGOT, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.GOLD_NUGGET, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.AMETHYST_CLUSTER, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.STRING, PresetTag.MOB_DROPS),
          new Expectation(Items.LEATHER, PresetTag.MOB_DROPS),
          new Expectation(Items.SLIME_BALL, PresetTag.MOB_DROPS),
          new Expectation(Items.BLAZE_ROD, PresetTag.MOB_DROPS),
          new Expectation(Items.WHEAT, PresetTag.NATURE),
          new Expectation(Items.RED_DYE, PresetTag.DECORATION),
          new Expectation(Items.PURPLE_STAINED_GLASS, PresetTag.DECORATION));

  private static final List<Expectation> EXCLUSIONS =
      List.of(
          new Expectation(Items.PAPER, PresetTag.TOOLS),
          new Expectation(Items.BOOK, PresetTag.TOOLS),
          new Expectation(Items.WRITABLE_BOOK, PresetTag.TOOLS),
          new Expectation(Items.ENCHANTED_BOOK, PresetTag.TOOLS),
          new Expectation(Items.WRITTEN_BOOK, PresetTag.TOOLS),
          new Expectation(Items.KNOWLEDGE_BOOK, PresetTag.TOOLS),
          new Expectation(Items.GLASS_BOTTLE, PresetTag.TOOLS),
          new Expectation(Items.SHIELD, PresetTag.TOOLS),
          new Expectation(Items.DIAMOND_SWORD, PresetTag.TOOLS),
          new Expectation(Items.BOW, PresetTag.TOOLS),
          new Expectation(Items.CROSSBOW, PresetTag.TOOLS),
          new Expectation(Items.BONE_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.HAY_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.DRIED_KELP_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.SLIME_BLOCK, PresetTag.ORES_AND_MINERALS));

  private static final List<Expectation> MINERAL_BLOCKS =
      List.of(
          new Expectation(Items.IRON_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.GOLD_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.DIAMOND_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.REDSTONE_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.COAL_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.LAPIS_BLOCK, PresetTag.ORES_AND_MINERALS),
          new Expectation(Items.NETHERITE_BLOCK, PresetTag.ORES_AND_MINERALS));

  private final PresetTagResolver resolver = new PresetTagResolver();

  private record Expectation(Item item, PresetTag preset) {}

  @CustomTestProvider
  public Collection<TestFunction> everyNamedItemIsFiledUnderTheExpectedPreset() {
    return EXPECTATIONS.stream().map(expectation -> filingCase("files", expectation)).toList();
  }

  @CustomTestProvider
  public Collection<TestFunction> conventionTagsCarryItemsNoVanillaTagCovers() {
    return CONVENTION_ONLY.stream()
        .map(expectation -> filingCase("convention", expectation))
        .toList();
  }

  @CustomTestProvider
  public Collection<TestFunction> noPresetHoldsAnItemItsNameDoesNotPromise() {
    return EXCLUSIONS.stream().map(this::exclusionCase).toList();
  }

  @CustomTestProvider
  public Collection<TestFunction> everyMineralStorageBlockIsStillAMineral() {
    return MINERAL_BLOCKS.stream()
        .map(expectation -> filingCase("mineral-block", expectation))
        .toList();
  }

  private TestFunction exclusionCase(Expectation expectation) {
    return new TestFunction(
        BATCH,
        "presettagresolver.excludes."
            + Registries.ITEM.getId(expectation.item()).getPath()
            + "."
            + expectation.preset().id(),
        FabricGameTest.EMPTY_STRUCTURE,
        TICK_LIMIT,
        0L,
        true,
        context -> assertNotFiledUnder(context, expectation));
  }

  private void assertNotFiledUnder(TestContext context, Expectation expectation) {
    Set<PresetTag> presets = resolver.resolve(expectation.item());

    context.assertFalse(
        presets.contains(expectation.preset()),
        Registries.ITEM.getId(expectation.item())
            + " should not be filed under "
            + expectation.preset().id()
            + " but was filed under "
            + presets);
    context.complete();
  }

  private TestFunction filingCase(String behaviour, Expectation expectation) {
    return new TestFunction(
        BATCH,
        "presettagresolver."
            + behaviour
            + "."
            + Registries.ITEM.getId(expectation.item()).getPath()
            + "."
            + expectation.preset().id(),
        FabricGameTest.EMPTY_STRUCTURE,
        TICK_LIMIT,
        0L,
        true,
        context -> assertFiledUnder(context, expectation));
  }

  private void assertFiledUnder(TestContext context, Expectation expectation) {
    Set<PresetTag> presets = resolver.resolve(expectation.item());

    context.assertTrue(
        presets.contains(expectation.preset()),
        Registries.ITEM.getId(expectation.item())
            + " should be filed under "
            + expectation.preset().id()
            + " but was filed under "
            + presets);
    context.complete();
  }
}
