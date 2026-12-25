package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.ModBlocks;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TerminalAccessGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String BATCH = "server-config";
  private static final int TICK_LIMIT = 40;

  private static final BlockPos TERMINAL = new BlockPos(3, 1, 3);

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void theServerDefaultDecidesWhatANewTerminalStartsAs(TestContext context) {
    setServerDefault(context, TerminalAccessMode.OPEN);
    ServerPlayerEntity owner = player(context);

    ownedBy(context, owner);

    TerminalAccessMode placed = terminal(context).settings().accessMode();
    ServerSettings.restore(context.getWorld(), TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE);
    context.assertTrue(
        placed == TerminalAccessMode.OPEN,
        "A server that has opened its terminals up should not need telling twice, got " + placed);
    context.getWorld().getServer().getPlayerManager().remove(owner);
    context.complete();
  }

  private static void ownedBy(TestContext context, ServerPlayerEntity owner) {
    context.setBlockState(TERMINAL, ModBlocks.TERMINAL.getDefaultState());
    ModBlocks.TERMINAL.onPlaced(
        context.getWorld(),
        absolute(context),
        context.getBlockState(TERMINAL),
        owner,
        ModBlocks.TERMINAL.asItem().getDefaultStack());
  }

  private static ServerPlayerEntity player(TestContext context) {
    return context.createMockCreativeServerPlayerInWorld();
  }

  private static void setServerDefault(TestContext context, TerminalAccessMode mode) {
    ServerSettings.change(
        context.getWorld(), TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE, mode);
  }

  private static TerminalBlockEntity terminal(TestContext context) {
    return context.getBlockEntity(TERMINAL);
  }

  private static BlockPos absolute(TestContext context) {
    return context.getAbsolutePos(TERMINAL);
  }
}
