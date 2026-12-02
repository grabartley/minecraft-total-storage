package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerCardLayoutTest {
  private static final int BUTTONS_Y = ContainerCardLayout.BUTTONS_TOP + 1;
  private static final int FIRST_TAG_Y = ContainerCardLayout.LIST.rowY(0);

  @ParameterizedTest
  @CsvSource({"GENERAL, false", "FILTERED, true", "EXCLUDED, false"})
  void onlyAFilteredContainerShowsTheTagChecklist(ContainerRole role, boolean shown) {
    assertEquals(shown, ContainerCardLayout.showsTags(role));
  }

  static Stream<Arguments> buttons() {
    return Stream.of(
        Arguments.of(ContainerCardLayout.ROLE_X, ContainerCardTarget.ROLE),
        Arguments.of(
            ContainerCardLayout.ROLE_X + ContainerCardLayout.ROLE_WIDTH - 1,
            ContainerCardTarget.ROLE),
        Arguments.of(
            ContainerCardLayout.ROLE_X + ContainerCardLayout.ROLE_WIDTH, ContainerCardTarget.NONE),
        Arguments.of(ContainerCardLayout.RENAME_X, ContainerCardTarget.RENAME),
        Arguments.of(
            ContainerCardLayout.RENAME_X + ContainerCardLayout.ACTION_WIDTH,
            ContainerCardTarget.NONE),
        Arguments.of(ContainerCardLayout.OUTLINE_X, ContainerCardTarget.OUTLINE),
        Arguments.of(
            ContainerCardLayout.OUTLINE_X + ContainerCardLayout.ACTION_WIDTH - 1,
            ContainerCardTarget.OUTLINE));
  }

  @ParameterizedTest
  @MethodSource("buttons")
  void theButtonRowIsSplitBetweenRoleRenameAndOutline(int windowX, ContainerCardTarget target) {
    for (final ContainerRole role : ContainerRole.values()) {
      assertEquals(target, ContainerCardLayout.targetAt(windowX, BUTTONS_Y, role));
    }
  }

  @ParameterizedTest
  @CsvSource({"GENERAL, NONE", "FILTERED, TAGS", "EXCLUDED, NONE"})
  void theChecklistOnlyTakesClicksForAFilteredContainer(
      ContainerRole role, ContainerCardTarget target) {
    assertEquals(
        target, ContainerCardLayout.targetAt(ContainerCardLayout.LIST.left(), FIRST_TAG_Y, role));
  }

  @ParameterizedTest
  @EnumSource(ContainerRole.class)
  void aClickOffTheCardIsOutsideIt(ContainerRole role) {
    final PromptFrame frame = ContainerCardLayout.FRAME;

    assertEquals(
        ContainerCardTarget.OUTSIDE,
        ContainerCardLayout.targetAt(frame.left() - 1, frame.top(), role));
    assertEquals(
        ContainerCardTarget.OUTSIDE,
        ContainerCardLayout.targetAt(frame.left(), frame.bottom(), role));
    assertEquals(
        ContainerCardTarget.NONE, ContainerCardLayout.targetAt(frame.left(), frame.top(), role));
  }

  @Test
  void theThreeButtonsFillTheContentWidthWithoutOverlapping() {
    assertTrue(
        ContainerCardLayout.RENAME_X
            >= ContainerCardLayout.ROLE_X + ContainerCardLayout.ROLE_WIDTH);
    assertTrue(
        ContainerCardLayout.OUTLINE_X
            >= ContainerCardLayout.RENAME_X + ContainerCardLayout.ACTION_WIDTH);
    assertEquals(
        ContainerCardLayout.FRAME.contentLeft() + PromptFrame.CONTENT_WIDTH,
        ContainerCardLayout.OUTLINE_X + ContainerCardLayout.ACTION_WIDTH);
  }

  @Test
  void theKeyHintsFitInsideTheFrameBelowTheChecklist() {
    assertTrue(
        ContainerCardLayout.KEYS_TOP
            >= ContainerCardLayout.LIST.top() + ContainerCardLayout.LIST.trackHeight());
    assertTrue(ContainerCardLayout.KEYS_TOP + KeyCaps.HEIGHT <= ContainerCardLayout.FRAME.bottom());
  }
}
