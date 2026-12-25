package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.network.ContainerRoleEditPayload;
import com.grahambartley.totalstorage.network.ContainerSettingsRequestPayload;
import com.grahambartley.totalstorage.network.NetworkSettingsRequestPayload;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOffer;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOpener;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsEdits;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsService;
import com.grahambartley.totalstorage.screenhandler.TerminalViewerSync;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class ContainerSettingsOpenerGameTest implements FabricGameTest {
  private static final String BATCH = "container-settings-opener";
  private static final int TICK_LIMIT = 60;

  private final TerminalSettingsService panels = new TerminalSettingsService();
  private final TerminalSettingsEdits edits = new TerminalSettingsEdits(panels);

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void anEditFromTheCardReachesAnOpenTerminalScreen(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    ServerPlayerEntity guest = NetworkOperationFixture.alsoOpen(context);
    context.useBlock(NetworkOperationFixture.EAST_BARREL, owner);
    openSettings(owner);
    TerminalAddress address = TerminalAddress.of(context.getWorld(), terminal(context));

    edits.setRole(
        owner,
        new ContainerRoleEditPayload(
            owner.currentScreenHandler.syncId, east(context), ContainerRole.EXCLUDED));

    panels.request(
        guest,
        NetworkSettingsRequestPayload.showing(
            NetworkOperationFixture.handlerOf(guest).syncId, 0, 8));
    List<ServerPlayerEntity> refreshed =
        TerminalViewerSync.settingsViewersOn(context.getWorld().getServer(), address);
    context.assertTrue(
        refreshed.contains(owner) && refreshed.contains(guest),
        "An edit should refresh the card and the open terminal, it reaches " + refreshed.size());
    context.assertTrue(
        TerminalViewerSync.playersOn(context.getWorld().getServer(), address)
            .equals(List.of(guest)),
        "Only the guest has the terminal itself open");
    context.assertTrue(
        panels.viewFor(guest, NetworkOperationFixture.handlerOf(guest)).containers().get(0).role()
            == ContainerRole.EXCLUDED,
        "The terminal screen was not shown the role set from the card");
    NetworkOperationFixture.finish(context, owner, guest);
  }

  private static ContainerSettingsOffer openSettings(ServerPlayerEntity player) {
    return ContainerSettingsOpener.open(
        player, new ContainerSettingsRequestPayload(player.currentScreenHandler.syncId));
  }

  private static BlockPos east(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.EAST_BARREL);
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }
}
