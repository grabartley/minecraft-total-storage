package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.filter.TagCombinationMode;
import com.grahambartley.totalstorage.network.ListingRequestPayload;
import com.grahambartley.totalstorage.network.ModNetworking;
import com.grahambartley.totalstorage.network.TagEditPayload;
import com.grahambartley.totalstorage.operation.OperationGuards;
import com.grahambartley.totalstorage.screenhandler.TerminalListingService;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalTagEdits;
import com.grahambartley.totalstorage.screenhandler.TerminalTagPanelService;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.TerminalLookup;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.BeforeBatch;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class TerminalTagEditsGameTest implements FabricGameTest {
  private static final String BATCH = "terminal-tag-edits";
  private static final int TICK_LIMIT = 60;

  @BeforeBatch(batchId = BATCH)
  public void clearCooldowns(ServerWorld world) {
    OperationGuards.cooldowns().clear();
  }

  private final TerminalTagPanelService panels = new TerminalTagPanelService();
  private final TerminalTagEdits edits = new TerminalTagEdits(panels, new TerminalListingService());

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void theOwnerCanCreateATagAndItLandsOnTheBlock(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    final ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);

    final boolean applied = edits.edit(owner, TagEditPayload.create(syncId(owner), "Base Build"));

    context.assertTrue(applied, "The owner could not create a tag");
    context.assertTrue(tagsOf(context).contains("base-build"), "The tag is not on the terminal");
    NetworkOperationFixture.finish(context, owner);
  }

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void assigningEverythingMatchingLeavesWhatTheFilterExcludedAlone(TestContext context) {
    NetworkOperationFixture.stockedBarrel(
        context, NetworkOperationFixture.EAST_BARREL, Items.DIAMOND, 8);
    NetworkOperationFixture.stockedBarrel(
        context, NetworkOperationFixture.WEST_BARREL, Items.COBBLESTONE, 8);
    final ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    edits.edit(owner, TagEditPayload.create(syncId(owner), "castle"));
    narrowTo(owner, "cobblestone");

    edits.edit(owner, TagEditPayload.assignMatching(syncId(owner), "castle"));

    context.assertTrue(
        tagsOf(context).tagIdsFor("minecraft:cobblestone").contains("castle"),
        "The item the filter matched was not tagged");
    context.assertFalse(
        tagsOf(context).tagIdsFor("minecraft:diamond").contains("castle"),
        "An item the filter excluded was tagged anyway");
    NetworkOperationFixture.finish(context, owner);
  }

  private static void narrowTo(ServerPlayerEntity player, String search) {
    ModNetworking.listings()
        .request(
            player,
            new ListingRequestPayload(
                syncId(player), 0, 10, search, TagCombinationMode.DEFAULT, Set.of()));
  }

  private static NetworkTagSet tagsOf(TestContext context) {
    return TerminalLookup.settingsAt(
            context.getWorld(), context.getAbsolutePos(NetworkOperationFixture.TERMINAL))
        .orElseThrow()
        .tags();
  }

  private static int syncId(ServerPlayerEntity player) {
    return ((TerminalScreenHandler) player.currentScreenHandler).syncId;
  }
}
