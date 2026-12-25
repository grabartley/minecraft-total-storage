package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class SettingsActionTest {
  private static final int LEFT = GridClick.LEFT_BUTTON;
  private static final int RIGHT = GridClick.RIGHT_BUTTON;
  private static final ContainerRowTarget BODY = ContainerRowTarget.BODY;
  private static final ContainerRowTarget ROLE = ContainerRowTarget.ROLE;
  private static final boolean SHIFT = true;
  private static final boolean PLAIN = false;
  private static final boolean MAY = true;
  private static final boolean MAY_NOT = false;

  static Stream<Arguments> clicks() {
    return Stream.of(
        Arguments.of(LEFT, ROLE, PLAIN, MAY, SettingsAction.CYCLE_FORWARD),
        Arguments.of(RIGHT, ROLE, PLAIN, MAY, SettingsAction.CYCLE_BACK),
        Arguments.of(LEFT, ROLE, PLAIN, MAY_NOT, SettingsAction.REFUSED),
        Arguments.of(RIGHT, ROLE, PLAIN, MAY_NOT, SettingsAction.REFUSED),
        Arguments.of(LEFT, BODY, PLAIN, MAY, SettingsAction.LOCATE),
        Arguments.of(LEFT, BODY, PLAIN, MAY_NOT, SettingsAction.LOCATE),
        Arguments.of(RIGHT, BODY, PLAIN, MAY, SettingsAction.NONE),
        Arguments.of(RIGHT, BODY, PLAIN, MAY_NOT, SettingsAction.NONE),
        Arguments.of(LEFT, BODY, SHIFT, MAY, SettingsAction.EDIT),
        Arguments.of(RIGHT, BODY, SHIFT, MAY, SettingsAction.EDIT),
        Arguments.of(LEFT, ROLE, SHIFT, MAY, SettingsAction.EDIT),
        Arguments.of(RIGHT, ROLE, SHIFT, MAY, SettingsAction.EDIT),
        Arguments.of(LEFT, BODY, SHIFT, MAY_NOT, SettingsAction.REFUSED),
        Arguments.of(RIGHT, ROLE, SHIFT, MAY_NOT, SettingsAction.REFUSED));
  }

  @ParameterizedTest(name = "button {0}, target {1}, shift {2}, may {3}")
  @MethodSource("clicks")
  void aClickMeansWhatItsPlaceOnTheRowSays(
      int button,
      ContainerRowTarget target,
      boolean shiftDown,
      boolean mayAdminister,
      SettingsAction action) {
    assertEquals(action, SettingsAction.of(button, target, shiftDown, mayAdminister));
  }

  @ParameterizedTest
  @EnumSource(ContainerRowTarget.class)
  void aButtonWithNoMeaningIsHandedBack(ContainerRowTarget target) {
    assertEquals(
        SettingsAction.NONE, SettingsAction.of(GridClick.MIDDLE_BUTTON, target, SHIFT, MAY));
  }

  @ParameterizedTest(name = "button {0}")
  @MethodSource("buttons")
  void aClickOnNoRowIsHandedBack(int button) {
    assertEquals(
        SettingsAction.NONE, SettingsAction.of(button, ContainerRowTarget.NONE, PLAIN, MAY));
  }

  static Stream<Integer> buttons() {
    return Stream.of(LEFT, RIGHT);
  }
}
