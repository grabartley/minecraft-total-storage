package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.filter.FilterCandidate;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class QuickStackTargetTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));

  static Stream<Arguments> assignments() {
    return Stream.of(
        Arguments.of(ContainerAssignment.DEFAULT, "minecraft:diamond", true),
        Arguments.of(ContainerAssignment.of(ContainerRole.EXCLUDED), "minecraft:diamond", false),
        Arguments.of(
            ContainerAssignment.filtered(ContainerFilter.ofItems("minecraft:diamond")),
            "minecraft:diamond",
            true),
        Arguments.of(
            ContainerAssignment.filtered(ContainerFilter.ofItems("minecraft:diamond")),
            "minecraft:coal",
            false));
  }

  @ParameterizedTest(name = "{0} accepts {1}: {2}")
  @MethodSource("assignments")
  void aTargetAcceptsWhatItsAssignmentAccepts(
      ContainerAssignment assignment, String itemId, boolean expected) {
    QuickStackTarget target =
        QuickStackTarget.of(providerHolding(List.of()), assignment, NetworkTagSet.defaults());

    assertEquals(expected, target.accepts(new FilterCandidate(itemId, itemId, Set.of())));
  }

  @SuppressWarnings("unchecked")
  private static StorageProvider providerHolding(List<StorageView<ItemVariant>> views) {
    Storage<ItemVariant> storage = mock(Storage.class);
    when(storage.nonEmptyViews()).thenReturn(views);
    return StorageProvider.of(new StorageOrigin(OVERWORLD, new BlockPos(1, 64, 1)), storage);
  }

  private record Slot(String item, long amount, boolean blank) {}

  static Stream<Arguments> contents() {
    return Stream.of(
        Arguments.of("an empty container", List.of(), false),
        Arguments.of("one slot of it", List.of(new Slot("diamond", 8L, false)), true),
        Arguments.of(
            "one slot of it beside another kind",
            List.of(new Slot("coal", 1L, false), new Slot("diamond", 8L, false)),
            true),
        Arguments.of("only another kind", List.of(new Slot("coal", 64L, false)), false),
        Arguments.of("a blank slot", List.of(new Slot("diamond", 0L, true)), false),
        Arguments.of("a slot holding none", List.of(new Slot("diamond", 0L, false)), false));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("contents")
  void aTargetHoldsEveryKindInANonEmptySlot(String label, List<Slot> slots, boolean expected) {
    Map<String, ItemVariant> variants =
        Map.of("diamond", mock(ItemVariant.class), "coal", mock(ItemVariant.class));

    QuickStackTarget target =
        QuickStackTarget.unclaimed(
            providerHolding(slots.stream().map(slot -> view(slot, variants)).toList()));

    assertEquals(expected, target.holds(variants.get("diamond")));
  }

  @Test
  void aTargetHoldsNoBlankOrMissingVariant() {
    ItemVariant blank = mock(ItemVariant.class);
    when(blank.isBlank()).thenReturn(true);
    QuickStackTarget target = QuickStackTarget.unclaimed(providerHolding(List.of()));

    assertFalse(target.holds(blank));
    assertFalse(target.holds(null));
  }

  @SuppressWarnings("unchecked")
  private static StorageView<ItemVariant> view(Slot slot, Map<String, ItemVariant> variants) {
    StorageView<ItemVariant> view = mock(StorageView.class);
    when(view.getResource()).thenReturn(variants.get(slot.item()));
    when(view.getAmount()).thenReturn(slot.amount());
    when(view.isResourceBlank()).thenReturn(slot.blank());
    return view;
  }
}
