package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuickStackOutcomeTest {
  @Test
  void aStackedOutcomeCarriesWhatMovedAndWhereItWent() {
    QuickStackOutcome outcome = QuickStackOutcome.stacked(48L, 3);

    assertEquals(QuickStackResult.STACKED, outcome.result());
    assertEquals(48L, outcome.moved());
    assertEquals(3, outcome.containersTouched());
  }

  @ParameterizedTest
  @CsvSource({"REFUSED", "RATE_LIMITED", "NOTHING_TO_STACK"})
  void anOutcomeThatMovedNothingCountsNothing(String name) {
    QuickStackOutcome outcome =
        switch (QuickStackResult.valueOf(name)) {
          case REFUSED -> QuickStackOutcome.refused();
          case RATE_LIMITED -> QuickStackOutcome.rateLimited();
          default -> QuickStackOutcome.nothingToStack();
        };

    assertEquals(0L, outcome.moved());
    assertEquals(0, outcome.containersTouched());
  }

  @ParameterizedTest(name = "{0} moving {1} items into {2} containers")
  @CsvSource({
    "NOTHING_TO_STACK, 5, 1",
    "STACKED, 0, 1",
    "STACKED, 5, 0",
    "NOTHING_TO_STACK, -1, 0"
  })
  void aResultThatContradictsItsCountsIsRefused(
      QuickStackResult result, long moved, int containersTouched) {
    assertThrows(
        IllegalArgumentException.class,
        () -> new QuickStackOutcome(result, moved, containersTouched));
  }

  @Test
  void anOutcomeNeedsAResult() {
    assertThrows(NullPointerException.class, () -> new QuickStackOutcome(null, 0L, 0));
  }
}
