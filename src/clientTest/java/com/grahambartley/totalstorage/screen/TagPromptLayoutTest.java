package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TagPromptLayoutTest {
  private static final PromptFrame FRAME = TagPromptLayout.FRAME;

  static Stream<Arguments> points() {
    return Stream.of(
        Arguments.of("the top left corner", FRAME.left(), FRAME.top(), true),
        Arguments.of(
            "the bottom right corner", FRAME.left() + FRAME.width() - 1, FRAME.bottom() - 1, true),
        Arguments.of("left of the prompt", FRAME.left() - 1, FRAME.top(), false),
        Arguments.of("below the prompt", FRAME.left(), FRAME.bottom(), false));
  }

  @ParameterizedTest(name = "{0}: {3}")
  @MethodSource("points")
  void onlyAPointInsideThePromptIsOverIt(String where, int x, int y, boolean over) {
    assertEquals(over, TagPromptLayout.isOverPrompt(x, y));
  }
}
