package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ScreenButtonsTest {
  @Test
  void aContainerScreenCarriesSortAheadOfItsNetworkSettings() {
    assertEquals(
        List.of(ScreenButton.SORT, ScreenButton.CONTAINER_SETTINGS), ScreenButtons.of(false, true));
  }

  @Test
  void thePlayerInventoryCarriesQuickStackAheadOfSort() {
    assertEquals(
        List.of(ScreenButton.QUICK_STACK, ScreenButton.SORT), ScreenButtons.of(true, true));
  }

  @Test
  void aScreenThatCannotBeSortedStillQuickStacksFromTheInventory() {
    assertEquals(List.of(ScreenButton.QUICK_STACK), ScreenButtons.of(true, false));
  }

  @Test
  void aScreenThatCannotBeSortedMayStillOfferItsNetworkSettings() {
    assertEquals(List.of(ScreenButton.CONTAINER_SETTINGS), ScreenButtons.of(false, false));
  }

  @Test
  void theRowIsFixedOnceTheScreenIsBuilt() {
    assertThrows(
        UnsupportedOperationException.class,
        () -> ScreenButtons.of(true, true).add(ScreenButton.SORT));
  }

  static Stream<Arguments> offers() {
    return Stream.of(
        Arguments.of(List.of(), List.of()),
        Arguments.of(List.of(true), List.of(0)),
        Arguments.of(List.of(false), List.of(ScreenButtons.NO_PLACE)),
        Arguments.of(List.of(true, true), List.of(0, 1)),
        Arguments.of(List.of(true, false), List.of(0, ScreenButtons.NO_PLACE)),
        Arguments.of(List.of(false, true), List.of(ScreenButtons.NO_PLACE, 0)),
        Arguments.of(List.of(true, false, true), List.of(0, ScreenButtons.NO_PLACE, 1)));
  }

  @ParameterizedTest
  @MethodSource("offers")
  void onlyTheOfferedButtonsTakeAPlaceInTheRow(List<Boolean> offered, List<Integer> places) {
    assertEquals(places, ScreenButtons.placesOf(offered));
  }
}
