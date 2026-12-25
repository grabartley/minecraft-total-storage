package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import net.minecraft.client.gui.DrawContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VanillaSpriteTest {
  @ParameterizedTest(name = "active={0}, hovered={1}")
  @CsvSource({
    "true, false, BUTTON",
    "true, true, BUTTON_HIGHLIGHTED",
    "false, false, BUTTON_DISABLED",
    "false, true, BUTTON_DISABLED"
  })
  void aButtonLooksDisabledWhateverTheMouseDoesAndLitWhenHovered(
      boolean active, boolean hovered, VanillaSprite expected) {
    assertEquals(expected, VanillaSprite.button(active, hovered));
  }

  @ParameterizedTest(name = "focused={0}")
  @CsvSource({"true, TEXT_FIELD_HIGHLIGHTED", "false, TEXT_FIELD"})
  void aFieldIsHighlightedWhileItHasFocus(boolean focused, VanillaSprite expected) {
    assertEquals(expected, VanillaSprite.field(focused));
  }

  @Test
  void drawingASpriteStretchesItsTextureOverTheBoxGiven() {
    final DrawContext context = mock(DrawContext.class);

    VanillaSprite.SLOT.draw(context, 3, 4, 18, 18);

    verify(context).drawGuiTexture(VanillaSprite.SLOT.id(), 3, 4, 18, 18);
  }
}
