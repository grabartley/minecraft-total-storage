package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RoleTallyTest {
  @Test
  void aRoleThatIsMissingCountsAsTheDefaultOne() {
    RoleTally tally = RoleTally.of(Arrays.asList(null, null));

    assertEquals(2, tally.general());
    assertEquals(2, tally.total());
  }

  @Test
  void aNetworkWithNoContainersTalliesToNothing() {
    assertTrue(RoleTally.of(List.of()).isEmpty());
    assertTrue(RoleTally.of(null).isEmpty());
  }

  @Test
  void aRunOfRolesIsCountedIntoItsThreeKinds() {
    RoleTally tally =
        RoleTally.of(
            List.of(
                ContainerRole.EXCLUDED,
                ContainerRole.GENERAL,
                ContainerRole.FILTERED,
                ContainerRole.GENERAL,
                ContainerRole.FILTERED,
                ContainerRole.GENERAL));

    assertEquals(3, tally.general());
    assertEquals(2, tally.filtered());
    assertEquals(1, tally.excluded());
    assertEquals(6, tally.total());
    assertFalse(tally.isEmpty());
  }

  @ParameterizedTest(name = "{0} general, {1} filtered, {2} excluded")
  @CsvSource({"-1, 0, 0", "0, -1, 0", "0, 0, -1"})
  void aTallyCannotCountBelowZero(int general, int filtered, int excluded) {
    assertThrows(IllegalArgumentException.class, () -> new RoleTally(general, filtered, excluded));
  }
}
