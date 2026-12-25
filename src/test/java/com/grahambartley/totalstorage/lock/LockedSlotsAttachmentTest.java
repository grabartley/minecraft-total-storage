package com.grahambartley.totalstorage.lock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.gson.JsonElement;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class LockedSlotsAttachmentTest {
  private static List<LockedSlots> roundTripCases() {
    return List.of(
        LockedSlots.empty(),
        LockedSlots.of(List.of(0)),
        LockedSlots.of(List.of(35)),
        LockedSlots.of(List.of(0, 8, 9, 35)),
        LockedSlots.of(List.of(2, 14, 27)));
  }

  @ParameterizedTest
  @MethodSource("roundTripCases")
  void aSetSurvivesEncodingAndDecoding(LockedSlots original) {
    JsonElement encoded =
        LockedSlotsAttachment.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
    LockedSlots decoded = LockedSlotsAttachment.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

    assertEquals(original, decoded);
  }

  @Test
  void anEncodedSetIsAnAscendingListOfIndices() {
    JsonElement encoded =
        LockedSlotsAttachment.CODEC
            .encodeStart(JsonOps.INSTANCE, LockedSlots.of(List.of(30, 2, 17)))
            .getOrThrow();

    assertEquals("[2,17,30]", encoded.toString());
  }

  @Test
  void twoEqualSetsEncodeIdenticallyWhateverOrderBuiltThem() {
    LockedSlots ascending = LockedSlots.empty().with(3).with(11);
    LockedSlots descending = LockedSlots.empty().with(11).with(3);

    assertEquals(
        LockedSlotsAttachment.CODEC
            .encodeStart(JsonOps.INSTANCE, ascending)
            .getOrThrow()
            .toString(),
        LockedSlotsAttachment.CODEC
            .encodeStart(JsonOps.INSTANCE, descending)
            .getOrThrow()
            .toString());
  }

  @Test
  void storedIndicesOutsideTheInventoryAreDroppedOnRead() {
    JsonElement tampered =
        LockedSlotsAttachment.CODEC
            .encodeStart(JsonOps.INSTANCE, LockedSlots.of(List.of(4)))
            .getOrThrow();
    tampered.getAsJsonArray().add(9999);
    tampered.getAsJsonArray().add(-1);

    LockedSlots decoded =
        LockedSlotsAttachment.CODEC.parse(JsonOps.INSTANCE, tampered).getOrThrow();

    assertEquals(LockedSlots.of(List.of(4)), decoded);
  }

  @Test
  void anEmptySetDecodesBackToNoLocks() {
    JsonElement encoded =
        LockedSlotsAttachment.CODEC.encodeStart(JsonOps.INSTANCE, LockedSlots.empty()).getOrThrow();

    assertTrue(LockedSlotsAttachment.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow().isEmpty());
  }

  @ParameterizedTest
  @CsvSource({"3, LOCKED, true", "0, LOCKED, true", "35, LOCKED, true", "7, UNLOCKED, false"})
  void aToggleSwitchesTheLockOnThatSlotOnly(int slot, LockToggleOutcome outcome, boolean locked) {
    PlayerEntity player = playerWithLocks(LockedSlots.of(List.of(2, 7)));

    assertEquals(outcome, LockedSlotsAttachment.toggle(player, slot));

    LockedSlots before = LockedSlots.of(List.of(2, 7));
    verify(player)
        .setAttached(LockedSlotsAttachment.TYPE, locked ? before.with(slot) : before.without(slot));
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 36, 40, Integer.MIN_VALUE, Integer.MAX_VALUE})
  void aSlotOutsideTheInventoryIsRejectedAndLeavesTheLocksAlone(int slot) {
    PlayerEntity player = playerWithLocks(LockedSlots.of(List.of(2, 7)));

    assertEquals(LockToggleOutcome.REJECTED, LockedSlotsAttachment.toggle(player, slot));

    verify(player, never()).setAttached(any(), any());
  }

  @Test
  void locksAreSentToTheirOwnerOnly() {
    ServerPlayerEntity owner = mock(ServerPlayerEntity.class);
    ServerPlayerEntity bystander = mock(ServerPlayerEntity.class);

    assertTrue(LockedSlotsAttachment.SYNC_PREDICATE.test(owner, owner));
    assertFalse(LockedSlotsAttachment.SYNC_PREDICATE.test(owner, bystander));
  }

  private static PlayerEntity playerWithLocks(LockedSlots locks) {
    PlayerEntity player = mock(PlayerEntity.class);
    when(player.getAttachedOrElse(LockedSlotsAttachment.TYPE, LockedSlots.empty()))
        .thenReturn(locks);
    return player;
  }
}
