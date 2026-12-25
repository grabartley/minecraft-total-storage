package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.ModBlocks;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.claim.ContainerOwnership;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class ContainerOwnershipGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String BATCH = "container-ownership";
  private static final int RADIUS = 2;

  private static final BlockPos WEST_TERMINAL = new BlockPos(1, 1, 3);
  private static final BlockPos EAST_TERMINAL = new BlockPos(5, 1, 3);
  private static final BlockPos BARREL = new BlockPos(3, 1, 3);

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = 40)
  public void aContainerInTwoRadiiJoinsOnlyTheFirstNetwork(TestContext context) {
    context.setBlockState(BARREL, Blocks.BARREL);
    powerOn(context, WEST_TERMINAL);
    powerOn(context, EAST_TERMINAL);

    assertOwnedBy(context, BARREL, WEST_TERMINAL);
    context.assertTrue(
        network(context, EAST_TERMINAL).containers().isEmpty(),
        "The second terminal listed a container the first one already owns");
    finish(context, WEST_TERMINAL, EAST_TERMINAL);
  }

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = 40)
  public void breakingTheOwnerHandsTheContainerOver(TestContext context) {
    overlapOwnedByTheWest(context);

    context.setBlockState(WEST_TERMINAL, Blocks.AIR);

    assertOwnedBy(context, BARREL, EAST_TERMINAL);
    finish(context, WEST_TERMINAL, EAST_TERMINAL);
  }

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = 40)
  public void aReloadKeepsTheOwnerEvenWhenTheOtherTerminalLoadsFirst(TestContext context) {
    overlapOwnedByTheWest(context);
    stop(context, WEST_TERMINAL);
    stop(context, EAST_TERMINAL);

    load(context, EAST_TERMINAL);
    load(context, WEST_TERMINAL);

    assertOwnedBy(context, BARREL, WEST_TERMINAL);
    context.assertTrue(
        network(context, EAST_TERMINAL).containers().isEmpty(),
        "The terminal that loaded first took a container saved as another terminal's");
    finish(context, WEST_TERMINAL, EAST_TERMINAL);
  }

  private static void overlapOwnedByTheWest(TestContext context) {
    context.setBlockState(BARREL, Blocks.BARREL);
    powerOn(context, WEST_TERMINAL);
    powerOn(context, EAST_TERMINAL);
    assertOwnedBy(context, BARREL, WEST_TERMINAL);
  }

  private static void powerOn(TestContext context, BlockPos terminal) {
    context.setBlockState(terminal, ModBlocks.TERMINAL.getDefaultState());
    context
        .<TerminalBlockEntity>getBlockEntity(terminal)
        .updateSettings(settings -> settings.withRadius(RADIUS));
    context.setBlockState(terminal.north(), Blocks.REDSTONE_BLOCK);
  }

  private static void stop(TestContext context, BlockPos terminal) {
    TerminalNetworks.registry()
        .deactivate(TerminalAddress.of(context.getWorld(), context.getAbsolutePos(terminal)))
        .ifPresent(NetworkMembership::powerOff);
  }

  private static void load(TestContext context, BlockPos terminal) {
    TerminalNetworks.power()
        .loaded(
            context.getWorld(), context.getAbsolutePos(terminal), context.getBlockState(terminal));
  }

  private static NetworkMembership network(TestContext context, BlockPos terminal) {
    return TerminalNetworks.power()
        .network(context.getWorld(), context.getAbsolutePos(terminal))
        .orElseThrow();
  }

  private static Optional<BlockPos> ownerOf(TestContext context, BlockPos container) {
    return ContainerOwnership.ownerOf(context.getWorld(), context.getAbsolutePos(container));
  }

  private static void assertOwnedBy(TestContext context, BlockPos container, BlockPos terminal) {
    context.assertTrue(
        ownerOf(context, container).equals(Optional.of(context.getAbsolutePos(terminal))),
        "The container at " + container + " is owned by " + ownerOf(context, container));
    context.assertTrue(
        network(context, terminal).reaches(context.getAbsolutePos(container)),
        "The owning terminal at " + terminal + " does not list its container");
  }

  private static void finish(TestContext context, BlockPos... terminals) {
    for (final BlockPos terminal : terminals) {
      TerminalNetworks.power().removed(context.getWorld(), context.getAbsolutePos(terminal));
    }
    context.complete();
  }
}
