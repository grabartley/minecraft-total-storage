package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.lock.LockToggleOutcome;
import com.grahambartley.totalstorage.lock.LockedSlots;
import com.grahambartley.totalstorage.lock.LockedSlotsAttachment;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class LockedSlotsAttachmentGameTest implements FabricGameTest {
  private static final String BATCH = "locked-slots";
  private static final int TICK_LIMIT = 20;
  private static final int LOCKED_SLOT = 3;
  private static final int FIRST_ARMOUR_SLOT = 36;
  private static final int OFFHAND_SLOT = 40;
  private static final List<Integer> SPREAD = List.of(0, LOCKED_SLOT, 35);

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aFreshPlayerHasNoLockedSlots(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    LockedSlots locks = LockedSlotsAttachment.get(player);

    context.assertTrue(locks.isEmpty(), "A player who has never locked anything should read empty");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void lockedSlotsSurviveTheNbtRoundTripThatSavesAndReloadsAWorld(TestContext context) {
    ServerPlayerEntity saved = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity reloaded = context.createMockCreativeServerPlayerInWorld();
    LockedSlotsAttachment.set(saved, LockedSlots.of(SPREAD));

    reloaded.readNbt(saved.writeNbt(new NbtCompound()));

    LockedSlots restored = LockedSlotsAttachment.get(reloaded);
    context.assertTrue(
        restored.equals(LockedSlots.of(SPREAD)),
        "Locks should come back from NBT but read " + restored);
    disconnectAndComplete(context, saved, reloaded);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aPlayerWithNoLocksWritesNothingToReadBack(TestContext context) {
    ServerPlayerEntity saved = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity reloaded = context.createMockCreativeServerPlayerInWorld();

    reloaded.readNbt(saved.writeNbt(new NbtCompound()));

    context.assertTrue(
        LockedSlotsAttachment.get(reloaded).isEmpty(),
        "A player who locked nothing should still read empty after a reload");
    disconnectAndComplete(context, saved, reloaded);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void lockedSlotsFollowThePlayerThroughDeath(TestContext context) {
    ServerPlayerEntity died = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity respawned = context.createMockCreativeServerPlayerInWorld();
    LockedSlotsAttachment.set(died, LockedSlots.of(List.of(LOCKED_SLOT)));

    respawnAfterDeath(died, respawned);

    context.assertTrue(
        LockedSlotsAttachment.get(respawned).isLocked(LOCKED_SLOT),
        "Slot " + LOCKED_SLOT + " should still be locked after respawning");
    disconnectAndComplete(context, died, respawned);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void deathEmptiesALockedSlotWithoutUnlockingIt(TestContext context) {
    ServerPlayerEntity died = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity respawned = context.createMockCreativeServerPlayerInWorld();
    died.getInventory().setStack(LOCKED_SLOT, new ItemStack(Items.DIAMOND_PICKAXE));
    LockedSlotsAttachment.set(died, LockedSlots.of(List.of(LOCKED_SLOT)));

    respawnAfterDeath(died, respawned);

    context.assertTrue(
        respawned.getInventory().getStack(LOCKED_SLOT).isEmpty(),
        "A lock preserves layout, not contents, so the slot should come back empty");
    context.assertTrue(
        LockedSlotsAttachment.get(respawned).isLocked(LOCKED_SLOT),
        "The empty slot should still be locked so the layout is preserved");
    disconnectAndComplete(context, died, respawned);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void theLockedSetIsOfferedToItsOwnerOnly(TestContext context) {
    ServerPlayerEntity owner = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity bystander = context.createMockCreativeServerPlayerInWorld();
    LockedSlotsAttachment.set(owner, LockedSlots.of(List.of(LOCKED_SLOT)));

    context.assertTrue(
        LockedSlotsAttachment.SYNC_PREDICATE.test(owner, owner),
        "The owning player should receive their own locks");
    context.assertFalse(
        LockedSlotsAttachment.SYNC_PREDICATE.test(owner, bystander),
        "Another player should never receive somebody else's locks");
    disconnectAndComplete(context, owner, bystander);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void onePlayersLocksDoNotLeakOntoAnother(TestContext context) {
    ServerPlayerEntity first = context.createMockCreativeServerPlayerInWorld();
    ServerPlayerEntity second = context.createMockCreativeServerPlayerInWorld();

    LockedSlotsAttachment.set(first, LockedSlots.of(List.of(LOCKED_SLOT)));

    context.assertTrue(
        LockedSlotsAttachment.get(second).isEmpty(),
        "Locking a slot for one player should leave every other player untouched");
    disconnectAndComplete(context, first, second);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void theLockableRangeCoversTheMainInventoryAndNothingElse(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    for (int slot = LockedSlots.FIRST_SLOT; slot <= LockedSlots.LAST_SLOT; slot++) {
      player.getInventory().setStack(slot, new ItemStack(Items.STONE));
    }

    context.assertTrue(
        player.getInventory().main.stream().noneMatch(ItemStack::isEmpty),
        "Every lockable index should land in the main inventory, leaving no gap");
    context.assertTrue(
        player.getInventory().armor.stream().allMatch(ItemStack::isEmpty),
        "The lockable range should stop before armour");
    context.assertTrue(
        player.getInventory().offHand.stream().allMatch(ItemStack::isEmpty),
        "The lockable range should stop before the offhand");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void togglingAnEmptySlotLocksItOnThePlayer(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    LockToggleOutcome outcome = LockedSlotsAttachment.toggle(player, LOCKED_SLOT);

    context.assertTrue(
        outcome == LockToggleOutcome.LOCKED, "First toggle should lock but reported " + outcome);
    context.assertTrue(
        LockedSlotsAttachment.get(player).isLocked(LOCKED_SLOT),
        "The lock should be readable from the player straight away");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void togglingTheSameSlotAgainUnlocksIt(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
    LockedSlotsAttachment.toggle(player, LOCKED_SLOT);

    LockToggleOutcome outcome = LockedSlotsAttachment.toggle(player, LOCKED_SLOT);

    context.assertTrue(
        outcome == LockToggleOutcome.UNLOCKED,
        "Second toggle should unlock but reported " + outcome);
    context.assertTrue(
        LockedSlotsAttachment.get(player).isEmpty(),
        "Unlocking the only locked slot should leave nothing locked");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void anArmourSlotIndexIsRejectedAndLeavesExistingLocksAlone(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();
    LockedSlotsAttachment.set(player, LockedSlots.of(List.of(2, 7)));

    LockToggleOutcome outcome = LockedSlotsAttachment.toggle(player, FIRST_ARMOUR_SLOT);

    context.assertTrue(
        outcome == LockToggleOutcome.REJECTED,
        "Armour is outside the lockable range but reported " + outcome);
    context.assertTrue(
        LockedSlotsAttachment.get(player).equals(LockedSlots.of(List.of(2, 7))),
        "A rejected toggle must not disturb the locks the player already had");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void anOffhandSlotIndexIsRejected(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    LockToggleOutcome outcome = LockedSlotsAttachment.toggle(player, OFFHAND_SLOT);

    context.assertTrue(
        outcome == LockToggleOutcome.REJECTED,
        "The offhand is outside the lockable range but reported " + outcome);
    context.assertTrue(
        LockedSlotsAttachment.get(player).isEmpty(), "A rejected toggle must lock nothing");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void aForgedIndexFarOutsideTheInventoryIsRejected(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    context.assertTrue(
        LockedSlotsAttachment.toggle(player, Integer.MAX_VALUE) == LockToggleOutcome.REJECTED,
        "A huge index should be rejected");
    context.assertTrue(
        LockedSlotsAttachment.toggle(player, -1) == LockToggleOutcome.REJECTED,
        "A negative index should be rejected");
    context.assertTrue(
        LockedSlotsAttachment.get(player).isEmpty(), "Forged indices must lock nothing");
    disconnectAndComplete(context, player);
  }

  @GameTest(templateName = FabricGameTest.EMPTY_STRUCTURE, batchId = BATCH, tickLimit = TICK_LIMIT)
  public void everySlotTheInventoryOffersCanBeLocked(TestContext context) {
    ServerPlayerEntity player = context.createMockCreativeServerPlayerInWorld();

    for (int slot = LockedSlots.FIRST_SLOT; slot <= LockedSlots.LAST_SLOT; slot++) {
      context.assertTrue(
          LockedSlotsAttachment.toggle(player, slot) == LockToggleOutcome.LOCKED,
          "Slot " + slot + " should be lockable");
    }

    context.assertEquals(
        LockedSlotsAttachment.get(player).count(),
        LockedSlots.SLOT_COUNT,
        "Every inventory slot should end up locked");
    disconnectAndComplete(context, player);
  }

  private static void respawnAfterDeath(ServerPlayerEntity died, ServerPlayerEntity respawned) {
    ServerPlayerEvents.AFTER_RESPAWN.invoker().afterRespawn(died, respawned, false);
  }

  private static void disconnectAndComplete(TestContext context, ServerPlayerEntity... players) {
    PlayerManager manager = context.getWorld().getServer().getPlayerManager();
    for (ServerPlayerEntity player : players) {
      manager.remove(player);
    }
    context.complete();
  }
}
