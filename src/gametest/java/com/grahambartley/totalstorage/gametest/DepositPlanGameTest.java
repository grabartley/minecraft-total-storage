package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.operation.DepositPlan;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class DepositPlanGameTest implements FabricGameTest {
  private static final String BATCH = "deposit-plan";
  private static final int TICK_LIMIT = 60;

  private static final String CUSTOM_TAG = "shinies";

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aFilterNamingAPresetMatchesWhatTheGameFilesUnderIt(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    NetworkOperationFixture.assign(
        context,
        NetworkOperationFixture.EAST_BARREL,
        ContainerAssignment.filtered(ContainerFilter.ofTags("ores_and_minerals")));

    context.assertTrue(
        routeFor(context, Items.DIAMOND).size() == 1,
        "A preset tag did not reach the item the game files under it");
    context.assertTrue(
        routeFor(context, Items.OAK_LOG).isEmpty(),
        "A preset tag matched an item that is not filed under it");
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aFilterNamingACustomTagMatchesWhatTheTerminalFiledUnderIt(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    NetworkOperationFixture.fileUnderCustomTag(context, CUSTOM_TAG, "minecraft:diamond");
    NetworkOperationFixture.assign(
        context,
        NetworkOperationFixture.EAST_BARREL,
        ContainerAssignment.filtered(ContainerFilter.ofTags(CUSTOM_TAG)));

    context.assertTrue(
        routeFor(context, Items.DIAMOND).size() == 1,
        "A custom tag did not reach the item the terminal filed under it");
    context.assertTrue(
        routeFor(context, Items.OAK_LOG).isEmpty(),
        "A custom tag matched an item nobody filed under it");
    NetworkOperationFixture.finish(context, player);
  }

  private DepositPlan plan(TestContext context) {
    return DepositPlan.of(context.getWorld(), terminal(context), network(context));
  }

  private static StorageOrigin originOf(TestContext context, BlockPos pos) {
    return StorageOrigin.of(context.getWorld(), context.getAbsolutePos(pos));
  }

  private List<StorageOrigin> routeFor(TestContext context, net.minecraft.item.Item item) {
    return plan(context).destinationsFor(ItemVariant.of(item));
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }

  private static NetworkMembership network(TestContext context) {
    return TerminalNetworks.power().network(context.getWorld(), terminal(context)).orElseThrow();
  }
}
