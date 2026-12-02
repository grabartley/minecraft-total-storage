package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ContainerSettingsOfferTest {
  @ParameterizedTest
  @CsvSource({
    "true, true, OFFERED",
    "true, false, DENIED",
    "false, true, NO_NETWORK",
    "false, false, NO_NETWORK"
  })
  void settingsAreOfferedOnlyToAnAdminOfARunningNetwork(
      boolean inARunningNetwork, boolean mayAdminister, ContainerSettingsOffer expected) {
    assertEquals(expected, ContainerSettingsOffer.of(inARunningNetwork, mayAdminister));
  }

  @ParameterizedTest
  @CsvSource({"OFFERED, true, false", "DENIED, false, true", "NO_NETWORK, false, true"})
  void everyRefusalSaysWhyAndAnOfferSaysNothing(
      ContainerSettingsOffer offer, boolean offered, boolean explains) {
    assertEquals(offered, offer.isOffered());
    assertEquals(explains, offer.refusal().isPresent());
  }
}
