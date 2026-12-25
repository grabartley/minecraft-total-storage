package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IconButtonSpritesTest {
  @ParameterizedTest(name = "available={0} hovered={1} held={2}: {3}")
  @CsvSource({
    "true, false, false, SORT",
    "true, true, false, SORT_HOVERED",
    "true, true, true, SORT_PRESSED",
    "true, false, true, SORT_PRESSED",
    "false, false, false, SORT_UNAVAILABLE",
    "false, true, true, SORT_UNAVAILABLE"
  })
  void everyStateOfAButtonWearsItsOwnSprite(
      boolean available, boolean hovered, boolean held, TerminalSprite expected) {
    assertEquals(expected, IconButtonSprites.SORT.select(available, hovered, held));
  }

  @ParameterizedTest
  @CsvSource({"0", "1", "2", "3"})
  void aSpriteSetWithAHoleInItIsRefused(int missing) {
    final TerminalSprite[] sprites = {
      TerminalSprite.SORT,
      TerminalSprite.SORT_HOVERED,
      TerminalSprite.SORT_PRESSED,
      TerminalSprite.SORT_UNAVAILABLE
    };
    sprites[missing] = null;

    assertThrows(
        NullPointerException.class,
        () -> new IconButtonSprites(sprites[0], sprites[1], sprites[2], sprites[3]));
  }
}
