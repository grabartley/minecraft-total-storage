package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ContainerAcceptanceTest {
  private static final String COBBLESTONE = "minecraft:cobblestone";

  @Test
  void aFilteredContainerAcceptsWhatItsFilterNames() {
    assertTrue(
        ContainerAcceptance.accepts(
            ContainerRole.FILTERED, ContainerFilter.ofItems(COBBLESTONE), COBBLESTONE, Set.of()));
  }

  @Test
  void aFilteredContainerRefusesWhatItsFilterDoesNotName() {
    assertFalse(
        ContainerAcceptance.accepts(
            ContainerRole.FILTERED,
            ContainerFilter.ofItems("minecraft:diamond"),
            COBBLESTONE,
            Set.of()));
  }

  @Test
  void aFilteredContainerAcceptsAnItemFiledUnderATagItNames() {
    assertTrue(
        ContainerAcceptance.accepts(
            ContainerRole.FILTERED, ContainerFilter.ofTags("stone"), COBBLESTONE, Set.of("stone")));
  }

  @Test
  void aMissingRoleIsTreatedAsTheDefaultOne() {
    assertTrue(ContainerAcceptance.accepts(null, null, COBBLESTONE, null));
  }

  @ParameterizedTest(name = "{0} with no filter accepts: {1}")
  @CsvSource({"GENERAL, true", "FILTERED, false", "EXCLUDED, false"})
  void onlyAGeneralContainerAcceptsAnItemNoFilterNames(ContainerRole role, boolean accepted) {
    assertEquals(
        accepted, ContainerAcceptance.accepts(role, ContainerFilter.NONE, COBBLESTONE, Set.of()));
  }
}
