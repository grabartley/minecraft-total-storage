package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.network.ContainerRoleEditPayload;
import com.grahambartley.totalstorage.network.ContainerSettingsRequestPayload;
import com.grahambartley.totalstorage.network.NetworkSettingsRequestPayload;
import com.grahambartley.totalstorage.network.TerminalRadiusEditPayload;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOffer;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsOpener;
import com.grahambartley.totalstorage.screenhandler.ContainerSettingsScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsEdits;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsHost;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsService;
import com.grahambartley.totalstorage.screenhandler.TerminalViewerSync;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerRoleEntry;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalLookup;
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
  public void anEditFromTheCardLandsInTheAssignmentTheTerminalStores(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    context.useBlock(NetworkOperationFixture.EAST_BARREL, owner);

    ContainerSettingsOffer offer = openSettings(owner);
    edits.setRole(
        owner,
        new ContainerRoleEditPayload(
            owner.currentScreenHandler.syncId, east(context), ContainerRole.EXCLUDED));

    context.assertTrue(offer.isOffered(), "The owner was refused their own container: " + offer);
    context.assertTrue(
        owner.currentScreenHandler instanceof ContainerSettingsScreenHandler card
            && card.container().equals(east(context)),
        "Asking for settings did not open the card on the barrel");
    context.assertTrue(
        TerminalLookup.settingsAt(context.getWorld(), terminal(context))
                .orElseThrow()
                .assignmentFor(east(context))
                .role()
            == ContainerRole.EXCLUDED,
        "The role set from the card is not the one the terminal stores");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void theCardIsSentOnlyItsOwnContainer(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.WEST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    context.useBlock(NetworkOperationFixture.EAST_BARREL, owner);
    openSettings(owner);
    TerminalSettingsHost card = (TerminalSettingsHost) owner.currentScreenHandler;

    panels.request(owner, NetworkSettingsRequestPayload.showing(card.syncId(), 0, 1));
    List<ContainerRoleEntry> shown = panels.viewFor(owner, card).containers();

    context.assertTrue(
        shown.size() == 1 && shown.get(0).container().equals(east(context)),
        "The card was sent " + shown.size() + " containers");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aPlayerWhoCannotAdministerTheTerminalIsRefused(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    ServerPlayerEntity stranger = NetworkOperationFixture.standingPlayer(context);
    context.useBlock(NetworkOperationFixture.EAST_BARREL, stranger);

    ContainerSettingsOffer offer = openSettings(stranger);

    context.assertTrue(
        offer == ContainerSettingsOffer.DENIED, "A stranger asking for settings got " + offer);
    context.assertFalse(
        stranger.currentScreenHandler instanceof ContainerSettingsScreenHandler,
        "A forged request opened the card for a stranger");
    NetworkOperationFixture.finish(context, owner, stranger);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aContainerInNoNetworkOffersNothing(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.FAR_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    context.useBlock(NetworkOperationFixture.FAR_BARREL, owner);

    ContainerSettingsOffer offer = openSettings(owner);

    context.assertTrue(
        offer == ContainerSettingsOffer.NO_NETWORK,
        "A barrel outside every network offered settings: " + offer);
    NetworkOperationFixture.finish(context, owner);
  }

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

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aForgedEditFromTheCardCannotReachPastItsOwnContainer(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.WEST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    context.useBlock(NetworkOperationFixture.EAST_BARREL, owner);
    openSettings(owner);
    int card = owner.currentScreenHandler.syncId;
    BlockPos west = context.getAbsolutePos(NetworkOperationFixture.WEST_BARREL);

    boolean otherContainer =
        edits.setRole(owner, new ContainerRoleEditPayload(card, west, ContainerRole.EXCLUDED));
    boolean wholeTerminal = edits.setRadius(owner, new TerminalRadiusEditPayload(card, 5));

    context.assertFalse(otherContainer, "The card changed the role of a container it is not on");
    context.assertFalse(wholeTerminal, "The card changed the terminal's radius");
    context.assertTrue(
        TerminalLookup.settingsAt(context.getWorld(), terminal(context))
                .orElseThrow()
                .assignmentFor(west)
                .role()
            == ContainerRole.DEFAULT,
        "A forged edit from the card landed on another container");
    NetworkOperationFixture.finish(context, owner);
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
