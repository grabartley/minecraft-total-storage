package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.lock.LockedSlots;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class PlayerSlotsTest {
  private final PlayerEntity player = mock(PlayerEntity.class);

  @BeforeEach
  void markEverySlotWithItsIndex() {
    PlayerInventory inventory = new PlayerInventory(player);
    IntStream.range(0, inventory.size())
        .forEach(index -> inventory.setStack(index, new ItemStack(Items.COBBLESTONE, index + 1)));
    when(player.getInventory()).thenReturn(inventory);
  }

  @Test
  void everyUnlockedSlotOfTheHotbarAndMainInventoryIsOffered() {
    assertEquals(range(0, 35), indicesOf(PlayerSlots.unlocked(player, LockedSlots.empty())));
  }

  @Test
  void aLockedSlotIsNotOffered() {
    List<Integer> offered = indicesOf(PlayerSlots.unlocked(player, LockedSlots.of(List.of(4, 21))));

    assertEquals(34, offered.size());
    assertTrue(offered.stream().noneMatch(List.of(4, 21)::contains));
  }

  private static List<Arguments> depositableSlots() {
    return List.of(
        Arguments.of(List.of(), false, range(0, 35)),
        Arguments.of(List.of(), true, range(9, 35)),
        Arguments.of(List.of(3, 9), true, range(10, 35)),
        Arguments.of(List.of(0, 35), false, range(1, 34)));
  }

  @ParameterizedTest
  @MethodSource("depositableSlots")
  void aDepositLeavesOutLockedSlotsAndTheHotbarWhenItIsKept(
      List<Integer> locked, boolean keepHotbar, List<Integer> expected) {
    assertEquals(
        expected, indicesOf(PlayerSlots.depositable(player, LockedSlots.of(locked), keepHotbar)));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 11, 35})
  void anIndexInsideTheRangeIsThatSlot(int index) {
    assertEquals(List.of(index), indicesOf(List.of(PlayerSlots.slotAt(player, index))));
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, Integer.MIN_VALUE, 36, 40, Integer.MAX_VALUE})
  void anIndexOutsideTheRangeIsRefused(int index) {
    assertThrows(IndexOutOfBoundsException.class, () -> PlayerSlots.slotAt(player, index));
  }

  private static List<Integer> range(int first, int last) {
    return IntStream.rangeClosed(first, last).boxed().toList();
  }

  private static List<Integer> indicesOf(List<SingleSlotStorage<ItemVariant>> slots) {
    return slots.stream().map(slot -> (int) slot.getAmount() - 1).toList();
  }
}
