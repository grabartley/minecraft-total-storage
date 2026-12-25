package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.operation.DepositOutcome;
import com.grahambartley.totalstorage.operation.DepositResult;
import com.grahambartley.totalstorage.operation.DepositService;
import com.grahambartley.totalstorage.operation.OperationGuards;
import com.grahambartley.totalstorage.operation.PlayerSlots;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class OperationGuardsGameTest implements FabricGameTest {
  private static final int TICK_LIMIT = 60;
  private static final int STACK = 64;

  private static final String SET_COOLDOWN_BATCH = "guards-cooldown-set";

  private static final String NO_COOLDOWN_BATCH = "guards-cooldown-off";
  private static final String HOTBAR_BATCH = "guards-hotbar";

  private final DepositService deposits = new DepositService();

  @BeforeBatch(batchId = SET_COOLDOWN_BATCH)
  public void clearBeforeSetCooldown(ServerWorld world) {
    OperationGuards.cooldowns().clear();
  }

  @BeforeBatch(batchId = NO_COOLDOWN_BATCH)
  public void clearBeforeNoCooldown(ServerWorld world) {
    OperationGuards.cooldowns().clear();
  }

  @BeforeBatch(batchId = HOTBAR_BATCH)
  public void clearBeforeHotbar(ServerWorld world) {
    OperationGuards.cooldowns().clear();
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = SET_COOLDOWN_BATCH,
      tickLimit = TICK_LIMIT)
  public void aSecondDepositAllInTheSameTickIsRefusedAndMovesNothing(TestContext context) {
    BarrelBlockEntity barrel =
        NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.DIAMOND, STACK));
    int syncId = NetworkOperationFixture.handlerOf(player).syncId;

    DepositOutcome second;
    try {
      ServerSettings.change(
          context.getWorld(), TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS, 10);
      deposits.depositAll(player, syncId);
      player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, STACK));
      second = deposits.depositAll(player, syncId);
    } finally {
      ServerSettings.restore(
          context.getWorld(), TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS);
    }

    context.assertTrue(
        second.result() == DepositResult.RATE_LIMITED,
        "A second deposit in the same tick should be rate limited, got " + second.result());
    context.assertTrue(
        player.getInventory().getStack(0).getCount() == STACK,
        "A rate limited deposit must move nothing");
    context.assertTrue(
        NetworkOperationFixture.countIn(barrel, Items.COBBLESTONE) == 0L,
        "A rate limited deposit reached the containers anyway");
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = NO_COOLDOWN_BATCH,
      tickLimit = TICK_LIMIT)
  public void aServerThatSetTheCooldownToNothingIsNeverRateLimited(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.DIAMOND, STACK));
    int syncId = NetworkOperationFixture.handlerOf(player).syncId;

    DepositOutcome second;
    try {
      ServerSettings.change(
          context.getWorld(), TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS, 0);
      deposits.depositAll(player, syncId);
      player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, STACK));
      second = deposits.depositAll(player, syncId);
    } finally {
      ServerSettings.restore(
          context.getWorld(), TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS);
    }

    context.assertTrue(
        second.result() != DepositResult.RATE_LIMITED,
        "A cooldown of nothing should never refuse, got " + second.result());
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = HOTBAR_BATCH,
      tickLimit = TICK_LIMIT)
  public void depositAllReadsTheServersHotbarSetting(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 8));
    player.getInventory().setStack(PlayerSlots.HOTBAR_SLOTS, new ItemStack(Items.OAK_LOG, 8));

    try {
      ServerSettings.change(context.getWorld(), TotalStorageConfig.DEPOSIT_ALL_SKIPS_HOTBAR, true);
      deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);
    } finally {
      ServerSettings.restore(context.getWorld(), TotalStorageConfig.DEPOSIT_ALL_SKIPS_HOTBAR);
    }

    context.assertTrue(
        player.getInventory().getStack(0).getCount() == 8,
        "The hotbar was emptied while the server asked for it to be kept");
    context.assertTrue(
        player.getInventory().getStack(PlayerSlots.HOTBAR_SLOTS).isEmpty(),
        "The main inventory should still have been emptied");
    NetworkOperationFixture.finish(context, player);
  }
}
