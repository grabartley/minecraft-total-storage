package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.terminal.NetworkTagEntry;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import com.grahambartley.totalstorage.terminal.NetworkTagViewService;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class NetworkTagViewServiceGameTest implements FabricGameTest {
  private static final String BATCH = "network-tag-view";
  private static final int TICK_LIMIT = 60;

  private final NetworkTagViewService views = new NetworkTagViewService();

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aTagCountsTheItemsTheNetworkActuallyHoldsUnderIt(TestContext context) {
    NetworkOperationFixture.stockedBarrel(
        context, NetworkOperationFixture.EAST_BARREL, Items.COBBLESTONE, 8);
    final ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    NetworkOperationFixture.fileUnderCustomTag(context, "castle", "minecraft:cobblestone");

    final NetworkTagEntry castle =
        customTag(
            views.viewFor(
                owner, NetworkOperationFixture.handlerOf(owner).terminal(), Optional.empty()),
            "castle");

    context.assertTrue(
        castle.matchingItems() == 1,
        "The tag should count the one item held here, got " + castle.matchingItems());
    context.assertTrue(
        castle.assignedItems() == 1,
        "The tag should report the one item filed under it, got " + castle.assignedItems());
    NetworkOperationFixture.finish(context, owner);
  }

  private static NetworkTagEntry customTag(NetworkTagView view, String id) {
    return view.custom().stream()
        .filter(tag -> tag.id().equals(id))
        .findFirst()
        .orElseThrow(() -> new AssertionError("no custom tag " + id + " in the view"));
  }
}
