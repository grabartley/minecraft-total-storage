package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.storage.NetworkEligibility;
import java.util.Collection;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.test.CustomTestProvider;
import net.minecraft.test.TestContext;
import net.minecraft.test.TestFunction;
import net.minecraft.util.math.BlockPos;

public final class NetworkEligibilityGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String CLASSIFY_BATCH = "eligibility-classify";
  private static final int TICK_LIMIT = 20;

  private static final BlockPos CONTAINER = new BlockPos(1, 1, 1);

  private static final List<Block> ELIGIBLE =
      List.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.SHULKER_BOX);

  private static final List<Block> INELIGIBLE =
      List.of(
          Blocks.FURNACE,
          Blocks.BLAST_FURNACE,
          Blocks.SMOKER,
          Blocks.BREWING_STAND,
          Blocks.HOPPER,
          Blocks.DISPENSER,
          Blocks.DROPPER,
          Blocks.CRAFTER,
          Blocks.ENDER_CHEST,
          Blocks.CHISELED_BOOKSHELF,
          Blocks.JUKEBOX,
          Blocks.DECORATED_POT);

  private final NetworkEligibility eligibility = new NetworkEligibility();

  @CustomTestProvider
  public Collection<TestFunction> everyNamedBlockIsClassifiedCorrectly() {
    return java.util.stream.Stream.concat(
            ELIGIBLE.stream().map(block -> classificationCase(block, true)),
            INELIGIBLE.stream().map(block -> classificationCase(block, false)))
        .toList();
  }

  private TestFunction classificationCase(Block block, boolean expected) {
    return new TestFunction(
        CLASSIFY_BATCH,
        "networkeligibility."
            + (expected ? "eligible." : "ineligible.")
            + Registries.BLOCK.getId(block).getPath(),
        CONTAINER_PAD,
        TICK_LIMIT,
        0L,
        true,
        context -> assertClassification(context, block, expected));
  }

  private void assertClassification(TestContext context, Block block, boolean expected) {
    context.setBlockState(CONTAINER, block.getDefaultState());

    boolean actual =
        eligibility.allowsBlockAt(context.getWorld(), context.getAbsolutePos(CONTAINER));

    context.assertTrue(
        actual == expected,
        Registries.BLOCK.getId(block)
            + " should be "
            + (expected ? "eligible" : "ineligible")
            + " but was not");
    context.complete();
  }
}
