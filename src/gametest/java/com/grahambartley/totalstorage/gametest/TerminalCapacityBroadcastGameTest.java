package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerRoleService;
import com.grahambartley.totalstorage.terminal.NetworkCapacityService;
import com.grahambartley.totalstorage.terminal.TerminalCapacityBroadcast;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TerminalCapacityBroadcastGameTest implements FabricGameTest {
  private static final String BATCH = "terminal-capacity-broadcast";
  private static final int TICK_LIMIT = 60;

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aFillingNetworkLightsItsOwnBlockUpWithNoScreenOpen(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    owner.closeHandledScreen();

    sweep(context);

    context.assertTrue(isWarning(context), "The sweep should have lit the block on its own");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void theSweepTakesTheStateBackOffWhenTheNetworkEmpties(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    TerminalCapacityBroadcast sweeping = sweeper();
    sweeping.sweep(server(context));

    final BarrelBlockEntity barrel = context.getBlockEntity(NetworkOperationFixture.EAST_BARREL);
    barrel.clear();
    barrel.markDirty();
    sweeping.sweep(server(context));

    context.assertTrue(!isWarning(context), "The sweep should have cleared the block");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void anEmptyNetworkIsLeftAlone(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    sweep(context);

    context.assertTrue(!isWarning(context), "An empty network should leave the block alone");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aSettledNetworkIsPassedOverOnTheNextSweep(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    TerminalCapacityBroadcast sweeping = sweeper();

    sweeping.sweep(server(context));
    switchWarningOff(context);
    sweeping.sweep(server(context));

    context.assertTrue(
        !isWarning(context), "A settled network should be passed over rather than measured again");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void excludingAContainerBringsTheNetworkBackIntoTheSweep(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    TerminalCapacityBroadcast sweeping = sweeper();
    sweeping.sweep(server(context));

    new ContainerRoleService()
        .assign(
            context.getWorld(),
            terminal(context),
            TerminalCaller.of(owner),
            context.getAbsolutePos(NetworkOperationFixture.EAST_BARREL),
            ContainerRole.EXCLUDED);

    sweeping.sweep(server(context));
    context.assertTrue(
        !isWarning(context), "An excluded container leaves nothing to be near capacity with");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aRescanBringsTheNetworkBackIntoTheSweep(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    TerminalCapacityBroadcast sweeping = sweeper();
    sweeping.sweep(server(context));

    TerminalNetworks.power().rescan(context.getWorld(), terminal(context));

    switchWarningOff(context);
    sweeping.sweep(server(context));

    context.assertTrue(
        isWarning(context), "A rescan builds a fresh index, so the sweep should look again");
    NetworkOperationFixture.finish(context, owner);
  }

  private static void switchWarningOff(TestContext context) {
    context.setBlockState(
        NetworkOperationFixture.TERMINAL,
        context
            .getBlockState(NetworkOperationFixture.TERMINAL)
            .with(TerminalBlock.NEAR_CAPACITY, false));
  }

  private static void sweep(TestContext context) {
    sweeper().sweep(server(context));
  }

  private static TerminalCapacityBroadcast sweeper() {
    return new TerminalCapacityBroadcast(new NetworkCapacityService());
  }

  private static MinecraftServer server(TestContext context) {
    return context.getWorld().getServer();
  }

  private static boolean isWarning(TestContext context) {
    return context.getWorld().getBlockState(terminal(context)).get(TerminalBlock.NEAR_CAPACITY);
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }
}
