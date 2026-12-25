package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.ModBlocks;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.index.NetworkIndexSession;
import com.grahambartley.totalstorage.lifecycle.ContainerLifecycleRegistry;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ContainerDiscoveryScan;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

public final class ContainerRoleEvictionGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String BATCH = "container-roles";
  private static final int TICK_LIMIT = 40;
  private static final int RADIUS = 2;

  private static final BlockPos TERMINAL = new BlockPos(3, 1, 3);
  private static final BlockPos POWER = new BlockPos(3, 1, 2);
  private static final BlockPos BARREL = new BlockPos(4, 1, 3);

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void breakingAContainerForgetsTheRoleItWasGiven(TestContext context) {
    placeBarrel(context, BARREL);
    placePoweredTerminal(context);
    exclude(context, BARREL);

    context.setBlockState(BARREL, Blocks.AIR.getDefaultState());

    context.assertTrue(
        roleOf(context, BARREL) == ContainerRole.GENERAL,
        "A broken container should leave no role behind, left " + roleOf(context, BARREL));
    tearDown(context);
    context.complete();
  }

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aContainerLeavingWithItsChunkKeepsItsRole(TestContext context) {
    placeBarrel(context, BARREL);
    placeTerminal(context);
    exclude(context, BARREL);
    ContainerLifecycleRegistry lifecycle = new ContainerLifecycleRegistry();
    NetworkMembership membership = poweredNetwork(context, lifecycle);

    lifecycle.chunkUnloaded(
        context.getWorld().getRegistryKey(), new ChunkPos(absolute(context, BARREL)));

    context.assertTrue(
        roleOf(context, BARREL) == ContainerRole.EXCLUDED,
        "An unloaded chunk should not cost its containers their roles, left "
            + roleOf(context, BARREL));
    membership.powerOff();
    context.complete();
  }

  private static NetworkMembership poweredNetwork(
      TestContext context, ContainerLifecycleRegistry lifecycle) {
    NetworkMembership membership =
        new NetworkMembership(
            context.getWorld(),
            new ScanRegion(absolute(context, TERMINAL), RADIUS),
            NetworkIndexSession.forWorld(context.getWorld()),
            new ContainerDiscoveryScan(),
            lifecycle);
    membership.powerOn();
    return membership;
  }

  private static void placeTerminal(TestContext context) {
    context.setBlockState(TERMINAL, ModBlocks.TERMINAL.getDefaultState());
    terminal(context).updateSettings(settings -> settings.withRadius(RADIUS));
  }

  private static void placePoweredTerminal(TestContext context) {
    placeTerminal(context);
    context.setBlockState(POWER, Blocks.REDSTONE_BLOCK.getDefaultState());
  }

  private static void placeBarrel(TestContext context, BlockPos pos) {
    context.setBlockState(pos, Blocks.BARREL.getDefaultState());
  }

  private static void exclude(TestContext context, BlockPos container) {
    terminal(context)
        .updateSettings(
            settings ->
                settings.withContainerRole(absolute(context, container), ContainerRole.EXCLUDED));
  }

  private static ContainerRole roleOf(TestContext context, BlockPos container) {
    return terminal(context).settings().roleFor(absolute(context, container));
  }

  private static TerminalBlockEntity terminal(TestContext context) {
    return context.getBlockEntity(TERMINAL);
  }

  private static BlockPos absolute(TestContext context, BlockPos pos) {
    return context.getAbsolutePos(pos);
  }

  private static void tearDown(TestContext context) {
    TerminalNetworks.power().removed(context.getWorld(), absolute(context, TERMINAL));
  }
}
