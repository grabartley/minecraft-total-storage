package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.lock.LockedSlots;
import com.grahambartley.totalstorage.lock.LockedSlotsAttachment;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;

public final class LockedSlotsAttachmentGameTest implements FabricGameTest {
  private static final String BATCH = "locked-slots";
  private static final int TICK_LIMIT = 20;
  private static final int LOCKED_SLOT = 3;
  private static final List<Integer> SPREAD = List.of(0, LOCKED_SLOT, 35);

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
