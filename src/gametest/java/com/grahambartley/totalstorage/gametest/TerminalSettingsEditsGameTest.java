package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.access.TrustEditOutcome;
import com.grahambartley.totalstorage.access.TrustedPlayerNames;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.network.ContainerRoleEditPayload;
import com.grahambartley.totalstorage.network.TerminalActionPayload;
import com.grahambartley.totalstorage.network.TerminalTrustEditPayload;
import com.grahambartley.totalstorage.operation.OperationGuards;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsEdits;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsService;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerRoleService;
import com.grahambartley.totalstorage.terminal.TerminalAction;
import com.grahambartley.totalstorage.terminal.TerminalLookup;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TerminalSettingsEditsGameTest implements FabricGameTest {
  private static final String BATCH = "terminal-settings-edits";
  private static final int TICK_LIMIT = 60;

  private final TerminalSettingsService panels = new TerminalSettingsService();
  private final TerminalSettingsEdits edits = new TerminalSettingsEdits(panels);
  private final ContainerRoleService roles = new ContainerRoleService();

  @BeforeBatch(batchId = BATCH)
  public void clearCooldowns(ServerWorld world) {
    OperationGuards.cooldowns().clear();
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void theOwnerCanExcludeAContainerFromThePanel(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    boolean applied =
        edits.setRole(
            owner,
            new ContainerRoleEditPayload(syncId(owner), east(context), ContainerRole.EXCLUDED));

    context.assertTrue(applied, "The owner could not exclude their own container");
    context.assertTrue(
        roles.roleOf(context.getWorld(), terminal(context), east(context))
            == ContainerRole.EXCLUDED,
        "The role did not stick");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aRescanPicksUpAContainerPlacedSinceTheLastScan(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.WEST_BARREL);
    context.assertTrue(
        containerCount(context) == 1,
        "A barrel placed after the scan should not be in the network");

    edits.act(owner, new TerminalActionPayload(syncId(owner), TerminalAction.RESCAN));

    context.assertTrue(
        containerCount(context) == 2,
        "The rescan held "
            + containerCount(context)
            + " of the two barrels, with the region unchanged");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void removingATrustedPlayerFromThePanelClosesTheirScreen(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    ServerPlayerEntity friend = NetworkOperationFixture.standingPlayer(context);
    context
        .<TerminalBlockEntity>getBlockEntity(NetworkOperationFixture.TERMINAL)
        .updateSettings(settings -> settings.withAccessMode(TerminalAccessMode.TRUSTED));
    TerminalAccessControl.trust().trust(context.getWorld(), terminal(context), friend.getUuid());
    context.useBlock(NetworkOperationFixture.TERMINAL, friend);
    context.assertTrue(
        friend.currentScreenHandler instanceof TerminalScreenHandler,
        "The test needs the trusted player to have the terminal open");
    String shownName = TrustedPlayerNames.nameOf(context.getWorld().getServer(), friend.getUuid());

    TrustEditOutcome outcome =
        edits.setTrust(owner, new TerminalTrustEditPayload(syncId(owner), shownName, false));

    context.assertTrue(outcome == TrustEditOutcome.REMOVED, "Removing gave " + outcome);
    context.assertFalse(
        trustedOn(context).contains(friend.getUuid()), "The player is still trusted");
    context.assertFalse(
        friend.currentScreenHandler instanceof TerminalScreenHandler,
        "The removed player's screen should have closed");
    NetworkOperationFixture.finish(context, owner, friend);
  }

  private static Set<UUID> trustedOn(TestContext context) {
    return TerminalLookup.settingsAt(context.getWorld(), terminal(context)).orElseThrow().trusted();
  }

  private int containerCount(TestContext context) {
    return roles.containers(context.getWorld(), terminal(context)).size();
  }

  private static int syncId(ServerPlayerEntity player) {
    return ((TerminalScreenHandler) player.currentScreenHandler).syncId;
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }

  private static BlockPos east(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.EAST_BARREL);
  }
}
