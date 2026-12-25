package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.config.SortOrdering;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class ContainerEligibilityOverridesGameTest implements FabricGameTest {
  private static final String ADMIT_BATCH = "container-eligibility-admit";
  private static final String WITHDRAW_BATCH = "container-eligibility-withdraw";
  private static final String UNTOUCHED_BATCH = "container-eligibility-untouched";
  private static final int TICK_LIMIT = 60;

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = ADMIT_BATCH,
      tickLimit = TICK_LIMIT)
  public void admittingABlockBringsItIntoARunningNetworkWithNoRestart(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    context.setBlockState(NetworkOperationFixture.WEST_BARREL, Blocks.FURNACE.getDefaultState());
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    int denied = containerCount(context);
    admitFurnaces(context);
    int admitted = containerCount(context);
    ServerSettings.restore(context.getWorld(), TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES);

    context.assertTrue(denied == 1, "A furnace should start outside the network, held " + denied);
    context.assertTrue(
        admitted == 2,
        "Admitting the furnace should have brought it in, the network held " + admitted);
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = WITHDRAW_BATCH,
      tickLimit = TICK_LIMIT)
  public void withdrawingAnOverrideDropsTheBlockFromARunningNetwork(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    context.setBlockState(NetworkOperationFixture.WEST_BARREL, Blocks.FURNACE.getDefaultState());
    admitFurnaces(context);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    int admitted = containerCount(context);
    ServerSettings.restore(context.getWorld(), TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES);
    int withdrawn = containerCount(context);

    context.assertTrue(admitted == 2, "The override should have admitted the furnace");
    context.assertTrue(
        withdrawn == 1,
        "Withdrawing the override should have dropped the furnace, the network held " + withdrawn);
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = UNTOUCHED_BATCH,
      tickLimit = TICK_LIMIT)
  public void aConfigChangeLeavingEligibilityAloneDoesNotRebuildTheNetwork(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    NetworkMembership before = network(context);

    ServerSettings.change(
        context.getWorld(), TotalStorageConfig.SORT_ORDERING, SortOrdering.DISPLAY_NAME);
    NetworkMembership after = network(context);
    ServerSettings.restore(context.getWorld(), TotalStorageConfig.SORT_ORDERING);

    context.assertTrue(
        before == after, "A config change that moves no eligibility should scan nothing");
    NetworkOperationFixture.finish(context, owner);
  }

  private static void admitFurnaces(TestContext context) {
    ServerSettings.change(
        context.getWorld(),
        TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES,
        Map.of(Identifier.ofVanilla("furnace"), true));
  }

  private static int containerCount(TestContext context) {
    return TerminalNetworks.power().containerCount(context.getWorld(), terminal(context));
  }

  private static NetworkMembership network(TestContext context) {
    return TerminalNetworks.power().network(context.getWorld(), terminal(context)).orElseThrow();
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }
}
