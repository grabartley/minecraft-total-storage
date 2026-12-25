package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NetworkCapacityTest {
  @ParameterizedTest
  @CsvSource({"0,54,0", "1,54,2", "27,54,50", "53,54,99", "54,54,100", "1,1000,1"})
  void howFullItReadsRoundsUpSoAFreeSlotNeverReadsAsFull(int used, int total, int percent) {
    assertEquals(percent, new NetworkCapacity(used, total).percentUsed());
  }

  @Test
  void aNetworkWithNoWritableContainersIsUnknownRatherThanFull() {
    NetworkCapacity nothing = NetworkCapacity.EMPTY;

    assertTrue(nothing.isUnknown());
    assertFalse(nothing.isFull());
    assertEquals(0, nothing.percentUsed());
    assertFalse(nothing.isNearCapacity(90));
  }

  @Test
  void usingMoreSlotsThanExistIsRefusedRatherThanDrawn() {
    assertThrows(IllegalArgumentException.class, () -> new NetworkCapacity(10, 5));
  }

  @ParameterizedTest
  @CsvSource({"-1,5", "5,-1"})
  void countingBelowZeroIsRefused(int used, int total) {
    assertThrows(IllegalArgumentException.class, () -> new NetworkCapacity(used, total));
  }

  private static ContainerRoleEntry row(ContainerRole role, int used, int total) {
    return new ContainerRoleEntry(
        BlockPos.ORIGIN, "", role, List.of(), Optional.empty(), 0, 0L, used, total, 0.0);
  }

  @Test
  void theRoomOfANetworkIsTheRoomOfItsWritableContainersAddedUp() {
    NetworkCapacity capacity =
        NetworkCapacity.of(
            List.of(
                row(ContainerRole.GENERAL, 5, 27),
                row(ContainerRole.FILTERED, 9, 27),
                row(ContainerRole.GENERAL, 1, 54)));

    assertEquals(15, capacity.usedSlots());
    assertEquals(108, capacity.totalSlots());
    assertEquals(93, capacity.freeSlots());
  }

  @Test
  void anExcludedContainerIsCountedInNeitherTotal() {
    NetworkCapacity capacity =
        NetworkCapacity.of(
            List.of(row(ContainerRole.GENERAL, 5, 27), row(ContainerRole.EXCLUDED, 20, 27)));

    assertEquals(5, capacity.usedSlots());
    assertEquals(27, capacity.totalSlots());
  }

  @Test
  void aContainerThatCouldNotBeReadContributesNothing() {
    NetworkCapacity capacity =
        NetworkCapacity.of(
            List.of(row(ContainerRole.GENERAL, 0, 0), row(ContainerRole.GENERAL, 3, 27)));

    assertEquals(3, capacity.usedSlots());
    assertEquals(27, capacity.totalSlots());
  }

  @Test
  void aNetworkOfNoRowsKnowsNoRoom() {
    assertTrue(NetworkCapacity.of(List.of()).isUnknown());
  }

  @Test
  void aNetworkWhoseEveryContainerIsExcludedKnowsNoRoom() {
    NetworkCapacity capacity = NetworkCapacity.of(List.of(row(ContainerRole.EXCLUDED, 20, 27)));

    assertTrue(capacity.isUnknown());
    assertFalse(capacity.isFull());
  }

  @ParameterizedTest(name = "{0} of {1} slots used leaves {2} free, full: {3}")
  @CsvSource({"20, 54, 34, false", "53, 54, 1, false", "54, 54, 0, true"})
  void aNetworkIsFullOnlyOnceNoSlotIsFree(int used, int total, int free, boolean full) {
    NetworkCapacity capacity = new NetworkCapacity(used, total);

    assertEquals(free, capacity.freeSlots());
    assertEquals(full, capacity.isFull());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "just under the threshold, 89, 100, 90, false",
    "at the threshold, 90, 100, 90, true",
    "one slot free under a threshold of a hundred, 53, 54, 100, false",
    "full under a threshold of a hundred, 54, 54, 100, true",
    "a threshold of zero, 100, 100, 0, false",
    "a threshold below zero, 100, 100, -1, false"
  })
  void theWarningStartsAtTheThresholdAndAThresholdOfNothingNeverWarns(
      String label, int used, int total, int threshold, boolean warns) {
    assertEquals(warns, new NetworkCapacity(used, total).isNearCapacity(threshold));
  }
}
