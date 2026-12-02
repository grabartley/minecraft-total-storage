package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ContainerSettingsMirrorTest {
  @AfterEach
  void clear() {
    ContainerSettingsMirror.clear();
  }

  @Test
  void nothingIsOfferedUntilTheServerSaysSo() {
    assertFalse(ContainerSettingsMirror.isOfferedOn(0));
    assertFalse(ContainerSettingsMirror.isOfferedOn(ContainerSettingsMirror.NO_SCREEN));
  }

  @ParameterizedTest
  @CsvSource({"3, 3, true", "3, 4, false", "3, 0, false"})
  void anOfferOnlyCoversTheScreenItNamed(int offered, int asked, boolean expected) {
    ContainerSettingsMirror.offered(offered);

    assertEquals(expected, ContainerSettingsMirror.isOfferedOn(asked));
  }

  @Test
  void clearingForgetsTheOffer() {
    ContainerSettingsMirror.offered(3);

    ContainerSettingsMirror.clear();

    assertFalse(ContainerSettingsMirror.isOfferedOn(3));
  }
}
