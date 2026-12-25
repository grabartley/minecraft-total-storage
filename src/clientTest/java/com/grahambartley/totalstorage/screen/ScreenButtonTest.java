package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ScreenButtonTest {
  static Stream<Arguments> screens() {
    return Stream.of(
        Arguments.of(
            "the player inventory",
            true,
            true,
            List.of(ScreenButton.QUICK_STACK, ScreenButton.SORT)),
        Arguments.of(
            "a player inventory that cannot be sorted",
            true,
            false,
            List.of(ScreenButton.QUICK_STACK)),
        Arguments.of(
            "a container",
            false,
            true,
            List.of(ScreenButton.SORT, ScreenButton.CONTAINER_SETTINGS)),
        Arguments.of(
            "a container that cannot be sorted",
            false,
            false,
            List.of(ScreenButton.CONTAINER_SETTINGS)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void eachScreenCarriesItsOwnButtonsInOrder(
      String what, boolean playerInventory, boolean sortable, List<ScreenButton> carried) {
    assertEquals(carried, ScreenButton.carriedBy(playerInventory, sortable));
  }

  @Test
  void theRowIsFixedOnceTheScreenIsBuilt() {
    assertThrows(
        UnsupportedOperationException.class,
        () -> ScreenButton.carriedBy(true, true).add(ScreenButton.SORT));
  }
}
