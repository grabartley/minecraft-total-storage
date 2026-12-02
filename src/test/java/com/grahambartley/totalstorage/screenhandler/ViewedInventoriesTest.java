package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.DoubleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ViewedInventoriesTest {
  private static final int SLOTS_EACH = 3;

  static Stream<Arguments> screens() {
    Inventory chest = mock(Inventory.class);
    Inventory left = mock(Inventory.class);
    Inventory right = mock(Inventory.class);
    Inventory player = mock(Inventory.class);
    Inventory elsewhere = mock(Inventory.class);
    DoubleInventory doubled = mock(DoubleInventory.class);
    when(doubled.isPart(left)).thenReturn(true);
    when(doubled.isPart(right)).thenReturn(true);
    return Stream.of(
        Arguments.of("a chest that changed", List.of(chest, player), Set.of(chest), true),
        Arguments.of("an unrelated chest", List.of(chest, player), Set.of(elsewhere), false),
        Arguments.of("the left half of a double", List.of(doubled, player), Set.of(left), true),
        Arguments.of("the right half of a double", List.of(doubled, player), Set.of(right), true),
        Arguments.of("a double that changed", List.of(doubled, player), Set.of(doubled), true),
        Arguments.of("a double beside another", List.of(doubled, player), Set.of(chest), false),
        Arguments.of("the player's own slots", List.of(player), Set.of(player), true),
        Arguments.of("nothing changed", List.of(chest, player), Set.of(), false),
        Arguments.of("a screen with no slots", List.of(), Set.of(chest), false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void aScreenShowsAChangeOnlyWhenOneOfItsInventoriesMoved(
      String screen, List<Inventory> shown, Set<Inventory> changed, boolean expected) {
    assertEquals(expected, ViewedInventories.showAny(slotsOver(shown), changed));
  }

  private static List<Slot> slotsOver(List<Inventory> inventories) {
    List<Slot> slots = new ArrayList<>();
    for (Inventory inventory : inventories) {
      for (int index = 0; index < SLOTS_EACH; index++) {
        slots.add(new Slot(inventory, index, 0, 0));
      }
    }
    return slots;
  }

  private static Inventory blockAt(BlockPos pos) {
    BlockEntity block = mock(BlockEntity.class, withSettings().extraInterfaces(Inventory.class));
    when(block.getPos()).thenReturn(pos);
    return (Inventory) block;
  }

  static Stream<Arguments> openedContainers() {
    BlockPos left = new BlockPos(1, 64, 1);
    BlockPos right = new BlockPos(2, 64, 1);
    Inventory player = mock(PlayerInventory.class);
    return Stream.of(
        Arguments.of("a single chest", List.of(blockAt(left), player), List.of(left)),
        Arguments.of(
            "a double chest",
            List.of(new DoubleInventory(blockAt(left), blockAt(right)), player),
            List.of(left, right)),
        Arguments.of(
            "an inventory with no block", List.of(mock(Inventory.class), player), List.of()),
        Arguments.of("the player's own inventory", List.of(player), List.of()),
        Arguments.of("a screen with no slots", List.of(), List.of()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("openedContainers")
  void theContainerBehindAScreenIsNamedByEveryBlockItSpans(
      String label, List<Inventory> shown, List<BlockPos> expected) {
    List<Slot> slots = new ArrayList<>();
    for (Inventory inventory : shown) {
      slots.add(new Slot(inventory, 0, 0, 0));
    }

    assertEquals(expected, ViewedInventories.containersOf(slots));
  }
}
