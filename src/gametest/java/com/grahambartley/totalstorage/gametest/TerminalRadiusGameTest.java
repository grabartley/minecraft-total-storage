package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.ModBlocks;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import com.grahambartley.totalstorage.terminal.TerminalRadiusService;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TerminalRadiusGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String BATCH = "server-config";
  private static final int TICK_LIMIT = 40;

  private static final BlockPos TERMINAL = new BlockPos(3, 1, 3);
  private static final BlockPos POWER = new BlockPos(3, 1, 2);
  private static final BlockPos NEAR_BARREL = new BlockPos(4, 1, 3);
  private static final BlockPos FAR_BARREL = new BlockPos(5, 1, 3);

  private static final TerminalRadiusService RADIUS =
      new TerminalRadiusService(TerminalNetworks.power());

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void raisingTheRadiusBringsFurtherContainersIn(TestContext context) {
    stock(context, NEAR_BARREL, new ItemStack(Items.DIAMOND, 8));
    stock(context, FAR_BARREL, new ItemStack(Items.EMERALD, 5));
    placeTerminal(context, 1);
    switchOn(context);
    context.assertTrue(emeralds(context) == 0L, "The far barrel should start out of reach");

    setRadius(context, 2);

    context.assertTrue(
        emeralds(context) == 5L,
        "Raising the radius should reach the barrel it could not before, listed "
            + emeralds(context));
    context.assertTrue(
        diamonds(context) == 8L, "Raising the radius should keep what it already had");
    tearDown(context);
    context.complete();
  }

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void loweringTheServerMaximumShrinksATerminalAlreadyRunning(TestContext context) {
    stock(context, FAR_BARREL, new ItemStack(Items.EMERALD, 5));
    placeTerminal(context, 2);
    switchOn(context);
    context.assertTrue(emeralds(context) == 5L, "The terminal should have reached the far barrel");

    setServerMaximum(context, 1);

    long reachAfterClamp = emeralds(context);
    int runningRadius = network(context).region().radius();
    ServerSettings.restore(context.getWorld(), TotalStorageConfig.MAX_TERMINAL_RADIUS);

    context.assertTrue(
        reachAfterClamp == 0L,
        "Lowering the maximum should leave no terminal reaching further than it");
    context.assertTrue(
        runningRadius == 1, "The running terminal should walk a radius of 1, not " + runningRadius);
    tearDown(context);
    context.complete();
  }

  private static void placeTerminal(TestContext context, int radius) {
    context.setBlockState(TERMINAL, ModBlocks.TERMINAL.getDefaultState());
    terminal(context).updateSettings(settings -> settings.withRadius(radius));
  }

  private static void setRadius(TestContext context, int radius) {
    RADIUS.apply(context.getWorld(), absolute(context), radius);
  }

  private static void setServerMaximum(TestContext context, int maximum) {
    ServerSettings.change(context.getWorld(), TotalStorageConfig.MAX_TERMINAL_RADIUS, maximum);
  }

  private static void switchOn(TestContext context) {
    context.setBlockState(POWER, Blocks.REDSTONE_BLOCK.getDefaultState());
  }

  private static TerminalBlockEntity terminal(TestContext context) {
    return context.getBlockEntity(TERMINAL);
  }

  private static BlockPos absolute(TestContext context) {
    return context.getAbsolutePos(TERMINAL);
  }

  private static NetworkMembership network(TestContext context) {
    return TerminalNetworks.power().network(context.getWorld(), absolute(context)).orElse(null);
  }

  private static long diamonds(TestContext context) {
    return network(context).index().countOf(ItemVariant.of(Items.DIAMOND));
  }

  private static long emeralds(TestContext context) {
    return network(context).index().countOf(ItemVariant.of(Items.EMERALD));
  }

  private static void stock(TestContext context, BlockPos pos, ItemStack... stacks) {
    context.setBlockState(pos, Blocks.BARREL.getDefaultState());
    BarrelBlockEntity barrel = context.getBlockEntity(pos);
    for (int slot = 0; slot < stacks.length; slot++) {
      barrel.setStack(slot, stacks[slot]);
    }
  }

  private static void tearDown(TestContext context) {
    TerminalNetworks.power().removed(context.getWorld(), absolute(context));
  }
}
