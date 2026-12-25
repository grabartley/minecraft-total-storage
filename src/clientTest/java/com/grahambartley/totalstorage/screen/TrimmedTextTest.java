package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.client.font.TextHandler;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TrimmedTextTest {
  private static final int CHARACTER_WIDTH = 6;

  private static final String LONG_NAME = "Everything And More";

  private static final TextRenderer TEXT_RENDERER = mock(TextRenderer.class);

  @BeforeAll
  static void measureEveryCharacterTheSame() {
    when(TEXT_RENDERER.getTextHandler())
        .thenReturn(new TextHandler((codePoint, style) -> CHARACTER_WIDTH));
  }

  private static String plainOf(OrderedText text) {
    final StringBuilder plain = new StringBuilder();
    text.accept(
        (index, style, codePoint) -> {
          plain.appendCodePoint(codePoint);
          return true;
        });
    return plain.toString();
  }

  private static String trim(String text, int characters) {
    return plainOf(
        TrimmedText.toWidth(TEXT_RENDERER, Text.literal(text), characters * CHARACTER_WIDTH));
  }

  @Test
  void aNameThatFitsIsLeftExactlyAsItWas() {
    assertEquals("Ores", trim("Ores", 4));
  }

  @Test
  void aNameThatOverflowsSaysSoWithAnEllipsis() {
    assertEquals("Everyth...", trim(LONG_NAME, 10));
  }

  @ParameterizedTest
  @ValueSource(ints = {4, 8, 12, 18})
  void aTrimmedNameNeverDrawsWiderThanTheRoomItWasGiven(int characters) {
    assertTrue(
        trim(LONG_NAME, characters).length() <= characters,
        "'" + trim(LONG_NAME, characters) + "' is wider than " + characters + " characters");
  }

  @ParameterizedTest
  @ValueSource(ints = {4, 8, 12, 18})
  void aShortenedNameAlwaysEndsInTheEllipsis(int characters) {
    assertTrue(trim(LONG_NAME, characters).endsWith("..."));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, -40})
  void nothingIsDrawnIntoARowWithNoRoomInIt(int characters) {
    assertEquals("", trim(LONG_NAME, characters));
  }

  @Test
  void aRowTooNarrowForEvenTheEllipsisDrawsNothingRatherThanAStub() {
    assertEquals("", trim(LONG_NAME, 3));
  }

  @Test
  void anEmptyNameIsLeftEmpty() {
    assertEquals("", trim("", 4));
  }

  @Test
  void nothingAtAllCannotBeTrimmed() {
    assertThrows(NullPointerException.class, () -> TrimmedText.toWidth(TEXT_RENDERER, null, 24));
  }
}
