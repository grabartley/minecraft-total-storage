package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class ScreenButtonTest {
  @ParameterizedTest
  @EnumSource(ScreenButton.class)
  void everyButtonCarriesItsOwnSpriteSet(ScreenButton button) {
    assertNotNull(button.sprites());
    for (final ScreenButton other : ScreenButton.values()) {
      if (other != button) {
        assertNotEquals(button.sprites(), other.sprites());
      }
    }
  }

  @ParameterizedTest
  @EnumSource(ScreenButton.class)
  void everyButtonWearsADistinctSpriteWhenItIsUnavailable(ScreenButton button) {
    assertNotEquals(
        button.sprites().select(true, false, false), button.sprites().select(false, false, false));
  }

  @ParameterizedTest
  @EnumSource(ScreenButton.class)
  void everyButtonNamesItselfForTheTooltipAndTheNarrator(ScreenButton button) {
    assertNotNull(button.label());
    assertNotEquals("", button.label().getString());
  }

  @Test
  void aContainerScreenCarriesSortAheadOfItsNetworkSettings() {
    assertEquals(
        List.of(ScreenButton.SORT, ScreenButton.CONTAINER_SETTINGS),
        ScreenButton.carriedBy(false, true));
  }

  @Test
  void thePlayerInventoryCarriesQuickStackAheadOfSort() {
    assertEquals(
        List.of(ScreenButton.QUICK_STACK, ScreenButton.SORT), ScreenButton.carriedBy(true, true));
  }

  @Test
  void aScreenThatCannotBeSortedStillQuickStacksFromTheInventory() {
    assertEquals(List.of(ScreenButton.QUICK_STACK), ScreenButton.carriedBy(true, false));
  }

  @Test
  void aScreenThatCannotBeSortedMayStillOfferItsNetworkSettings() {
    assertEquals(List.of(ScreenButton.CONTAINER_SETTINGS), ScreenButton.carriedBy(false, false));
  }

  @Test
  void theRowIsFixedOnceTheScreenIsBuilt() {
    assertThrows(
        UnsupportedOperationException.class,
        () -> ScreenButton.carriedBy(true, true).add(ScreenButton.SORT));
  }
}
