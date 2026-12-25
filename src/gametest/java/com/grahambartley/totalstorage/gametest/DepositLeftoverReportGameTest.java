package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.operation.DepositOutcome;
import com.grahambartley.totalstorage.operation.DepositResult;
import com.grahambartley.totalstorage.operation.DepositService;
import com.grahambartley.totalstorage.operation.OperationMessages;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;

public final class DepositLeftoverReportGameTest implements FabricGameTest {
  private static final String BATCH = "deposit-leftover-report";
  private static final int TICK_LIMIT = 60;
  private static final int STACK = 64;

  private final DepositService deposits = new DepositService();

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aPartialDepositAccountsForWhatStayedBehindByItem(TestContext context) {
    BarrelBlockEntity barrel =
        NetworkOperationFixture.fullBarrel(
            context, NetworkOperationFixture.EAST_BARREL, Items.COBBLESTONE);
    barrel.setStack(0, new ItemStack(Items.COBBLESTONE, 40));
    barrel.markDirty();
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 30));
    player.getInventory().setStack(1, new ItemStack(Items.COBBLESTONE, 30));

    DepositOutcome outcome =
        deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);

    context.assertTrue(
        outcome.result() == DepositResult.PARTIAL,
        "Room for some of it should report a partial deposit, got " + outcome.result());
    context.assertTrue(
        outcome.leftoverKinds() == 1,
        "Two slots of one kind should report one kind, reported " + outcome.leftoverKinds());
    context.assertTrue(
        outcome.leftovers().get(0).variant().isOf(Items.COBBLESTONE),
        "The leftover should be named, got " + outcome.leftovers().get(0).variant());
    context.assertTrue(
        outcome.leftovers().get(0).amount()
            == NetworkOperationFixture.countCarried(player, Items.COBBLESTONE),
        "Reported "
            + outcome.leftovers().get(0).amount()
            + " left over but the player holds "
            + NetworkOperationFixture.countCarried(player, Items.COBBLESTONE));
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void aWholeDepositReportsNoLeftoversAtAll(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.DIAMOND, STACK));

    DepositOutcome outcome =
        deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);

    context.assertTrue(
        outcome.result() == DepositResult.DEPOSITED,
        "An empty barrel should take the lot, got " + outcome.result());
    context.assertTrue(
        outcome.leftoverKinds() == 0,
        "A whole deposit reported " + outcome.leftoverKinds() + " kinds left behind");
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void whatWouldNotFitIsReportedByItemRatherThanOnlyCounted(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.COBBLESTONE, 30));
    player.getInventory().setStack(1, new ItemStack(Items.OAK_LOG, 10));

    DepositOutcome outcome =
        deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);

    context.assertTrue(
        outcome.result() == DepositResult.NO_SPACE,
        "A full network should report no space, got " + outcome.result());
    context.assertTrue(
        outcome.leftoverKinds() == 2,
        "Two kinds stayed behind, reported " + outcome.leftoverKinds());
    context.assertTrue(
        outcome.leftovers().get(0).variant().isOf(Items.COBBLESTONE),
        "The largest leftover should be named first, got " + outcome.leftovers().get(0).variant());
    context.assertTrue(
        outcome.leftovers().get(0).amount() == 30L,
        "Counted " + outcome.leftovers().get(0).amount() + " of 30 cobblestone left behind");
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void freeSpaceThatOnlyFilteredContainersHoldIsNamedAsTheCause(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.WEST_BARREL);
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    NetworkOperationFixture.assign(
        context,
        NetworkOperationFixture.WEST_BARREL,
        ContainerAssignment.filtered(ContainerFilter.ofItems("minecraft:stone")));
    player.getInventory().setStack(0, new ItemStack(Items.DIRT_PATH, STACK));
    player.getInventory().setStack(1, new ItemStack(Items.DIRT_PATH, STACK));

    DepositOutcome outcome =
        deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);
    Text line = OperationMessages.forDeposit(outcome).orElseThrow();

    context.assertTrue(
        outcome.result() == DepositResult.ONLY_FILTERED_SPACE,
        "Free filtered space should be named as the cause, got " + outcome.result());
    context.assertTrue(
        keyOf(line).equals("operation.total-storage.deposit.filtered_only"),
        "Free filtered space borrowed another line, got " + keyOf(line));
    context.assertTrue(
        line.getString().contains("128 Dirt Path"),
        "The line should name what was offered, read " + line.getString());
    context.assertTrue(
        NetworkOperationFixture.countCarried(player, Items.DIRT_PATH) == 2L * STACK,
        "The inventory should be exactly as it was");
    NetworkOperationFixture.finish(context, player);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void freeGeneralSlotsThatRefuseTheItemAreNotBlamedOnFilters(TestContext context) {
    NetworkOperationFixture.fullBarrel(context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND);
    context.setBlockState(
        NetworkOperationFixture.WEST_BARREL, Blocks.SHULKER_BOX.getDefaultState());
    ServerPlayerEntity player = NetworkOperationFixture.openTerminal(context);
    player.getInventory().setStack(0, new ItemStack(Items.SHULKER_BOX, 1));

    DepositOutcome outcome =
        deposits.depositAll(player, NetworkOperationFixture.handlerOf(player).syncId);
    Text line = OperationMessages.forDeposit(outcome).orElseThrow();

    context.assertTrue(
        outcome.result() == DepositResult.NO_FITTING_SPACE,
        "A shulker box refused by an empty shulker box should say the free slots will not hold"
            + " it, got "
            + outcome.result());
    context.assertTrue(
        keyOf(line).equals("operation.total-storage.deposit.unfitting"),
        "Free general slots borrowed another line, got " + keyOf(line));
    context.assertTrue(
        NetworkOperationFixture.countCarried(player, Items.SHULKER_BOX) == 1L,
        "The inventory should be exactly as it was");
    NetworkOperationFixture.finish(context, player);
  }

  private static String keyOf(Text line) {
    return ((TranslatableTextContent) line.getContent()).getKey();
  }
}
