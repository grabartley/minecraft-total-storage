package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.ModBlocks;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.filter.TagCombinationMode;
import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingRow;
import com.grahambartley.totalstorage.network.ListingRequestPayload;
import com.grahambartley.totalstorage.screenhandler.TerminalListingService;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class TerminalListingServiceGameTest implements FabricGameTest {
  private static final String CONTAINER_PAD = "total-storage:container_pad";
  private static final String BATCH = "terminal-listing";
  private static final int TICK_LIMIT = 60;

  private static final BlockPos TERMINAL = new BlockPos(3, 1, 3);
  private static final BlockPos POWER = new BlockPos(3, 1, 2);
  private static final BlockPos BARREL = new BlockPos(4, 1, 3);
  private static final BlockPos STANDING = new BlockPos(3, 1, 4);

  private final TerminalListingService listings = new TerminalListingService();

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aRequestIsAnsweredWithWhatTheNetworkIsHoldingNow(TestContext context) {
    ServerPlayerEntity player = openTerminalWithAStockedBarrel(context);
    TerminalScreenHandler handler = handlerOf(player);

    request(player, handler);

    ListingPage<ItemVariant> page = listings.pageFor(player, handler);
    context.assertTrue(
        page.totalMatching() == 4,
        "The barrel holds four kinds of thing, listed " + page.totalMatching());
    context.assertTrue(
        countOf(page, Items.DIAMOND) == 64L,
        "The listing should total the diamonds, got " + countOf(page, Items.DIAMOND));
    finish(context, player);
  }

  @GameTest(templateName = CONTAINER_PAD, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aContainerFillingUpChangesWhatTheNextPageSays(TestContext context) {
    ServerPlayerEntity player = openTerminalWithAStockedBarrel(context);
    TerminalScreenHandler handler = handlerOf(player);
    request(player, handler);
    context.assertTrue(
        countOf(listings.pageFor(player, handler), Items.DIAMOND) == 64L,
        "The barrel should have started with one stack of diamonds");

    BarrelBlockEntity barrel = context.getBlockEntity(BARREL);
    barrel.setStack(4, new ItemStack(Items.DIAMOND, 32));
    barrel.markDirty();

    context.assertTrue(
        countOf(listings.pageFor(player, handler), Items.DIAMOND) == 96L,
        "A container filling up should show in the next page, got "
            + countOf(listings.pageFor(player, handler), Items.DIAMOND));
    finish(context, player);
  }

  private void request(ServerPlayerEntity player, TerminalScreenHandler handler) {
    listings.request(
        player,
        new ListingRequestPayload(handler.syncId, 0, 10, "", TagCombinationMode.DEFAULT, Set.of()));
  }

  private static long countOf(ListingPage<ItemVariant> page, Item item) {
    final List<ListingRow<ItemVariant>> rows = page.rows();
    for (final ListingRow<ItemVariant> row : rows) {
      if (row.variant().getItem() == item) {
        return row.count();
      }
    }
    return 0L;
  }

  private static ServerPlayerEntity openTerminalWithAStockedBarrel(TestContext context) {
    return openTerminalStockedWith(
        context, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.IRON_INGOT);
  }

  private static ServerPlayerEntity openTerminalStockedWith(TestContext context, Item... items) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
    BlockPos standing = context.getAbsolutePos(STANDING);
    player.refreshPositionAndAngles(
        standing.getX() + 0.5, standing.getY(), standing.getZ() + 0.5, 0.0f, 0.0f);

    context.setBlockState(BARREL, Blocks.BARREL.getDefaultState());
    BarrelBlockEntity barrel = context.getBlockEntity(BARREL);
    for (int slot = 0; slot < items.length; slot++) {
      barrel.setStack(slot, new ItemStack(items[slot], items[slot].getMaxCount()));
    }
    barrel.markDirty();

    context.setBlockState(TERMINAL, ModBlocks.TERMINAL.getDefaultState());
    ModBlocks.TERMINAL.onPlaced(
        context.getWorld(),
        context.getAbsolutePos(TERMINAL),
        context.getBlockState(TERMINAL),
        player,
        ModBlocks.TERMINAL.asItem().getDefaultStack());
    context.<TerminalBlockEntity>getBlockEntity(TERMINAL).updateSettings(s -> s.withRadius(1));
    context.setBlockState(POWER, Blocks.REDSTONE_BLOCK.getDefaultState());

    context.useBlock(TERMINAL, player);
    return player;
  }

  private static TerminalScreenHandler handlerOf(ServerPlayerEntity player) {
    return (TerminalScreenHandler) player.currentScreenHandler;
  }

  private static void finish(TestContext context, ServerPlayerEntity player) {
    player.closeHandledScreen();
    TerminalAccessControl.viewers().closedEverything(player.getUuid());
    context.getWorld().getServer().getPlayerManager().remove(player);
    TerminalNetworks.power().removed(context.getWorld(), context.getAbsolutePos(TERMINAL));
    context.complete();
  }
}
