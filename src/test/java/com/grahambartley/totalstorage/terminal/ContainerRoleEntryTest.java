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

class ContainerRoleEntryTest {
  private static final BlockPos SOMEWHERE = new BlockPos(8, 64, -3);

  private static ContainerRoleEntry entry(int variants, long items) {
    return new ContainerRoleEntry(
        SOMEWHERE,
        "",
        ContainerRole.GENERAL,
        List.of(),
        Optional.empty(),
        variants,
        items,
        0,
        27,
        4.0);
  }

  @Test
  void aContainerHoldingNothingIsToldApartFromOneHoldingSomething() {
    assertTrue(entry(0, 0L).isEmpty());
    assertFalse(entry(1, 1L).isEmpty());
  }

  @Test
  void anIconThatIsMissingIsTreatedAsNoneRatherThanThrowing() {
    assertTrue(
        new ContainerRoleEntry(
                SOMEWHERE, "", ContainerRole.GENERAL, List.of(), null, 0, 0L, 0, 0, 0.0)
            .icon()
            .isEmpty());
  }

  @Test
  void aRoleThatIsMissingBecomesTheDefaultOne() {
    assertEquals(
        ContainerRole.DEFAULT,
        new ContainerRoleEntry(SOMEWHERE, "", null, List.of(), Optional.empty(), 0, 0L, 0, 0, 0.0)
            .role());
  }

  @Test
  void aMutablePositionIsCopiedRatherThanHeld() {
    BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    ContainerRoleEntry row =
        new ContainerRoleEntry(
            moving, "", ContainerRole.GENERAL, List.of(), Optional.empty(), 0, 0L, 0, 0, 0.0);

    moving.set(9, 9, 9);

    assertEquals(new BlockPos(1, 2, 3), row.container());
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "variants below zero, -1, 0, 0, 27, 0",
    "items below zero, 0, -1, 0, 27, 0",
    "used slots below zero, 0, 0, -1, 0, 0",
    "total slots below zero, 0, 0, 0, -1, 0",
    "more slots used than there are, 0, 0, 28, 27, 0",
    "a distance below zero, 0, 0, 0, 27, -1"
  })
  void aRowThatCannotBeTrueIsRefused(
      String label, int variants, long items, int used, int total, double distance) {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ContainerRoleEntry(
                SOMEWHERE,
                "",
                ContainerRole.GENERAL,
                List.of(),
                Optional.empty(),
                variants,
                items,
                used,
                total,
                distance));
  }
}
