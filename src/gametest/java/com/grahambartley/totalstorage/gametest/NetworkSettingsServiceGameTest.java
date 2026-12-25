package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.terminal.NetworkSettingsService;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class NetworkSettingsServiceGameTest implements FabricGameTest {
  private static final String BATCH = "network-settings";

  private static final int TICK_LIMIT = 60;

  private final NetworkSettingsService settings = new NetworkSettingsService();

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void thePanelDescribesTheTerminalAsItStands(TestContext context) {
    NetworkOperationFixture.stockedBarrel(
        context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND, 5);
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.WEST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    NetworkSettingsView view = viewFor(owner, context, 0, 8);

    context.assertTrue(view.powered(), "A running terminal should report as powered");
    context.assertTrue(view.containerTotal() == 2, "Counted " + view.containerTotal());
    context.assertTrue(view.containers().size() == 2, "Sent " + view.containers().size() + " rows");
    NetworkOperationFixture.finish(context, owner);
  }

  private NetworkSettingsView viewFor(
      ServerPlayerEntity player, TestContext context, int offset, int length) {
    return settings.viewFor(player, terminal(context), new ListingWindow(offset, length));
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }
}
