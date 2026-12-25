package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import net.minecraft.client.font.TextRenderer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TerminalSearchBoxTest {
  @ParameterizedTest
  @CsvSource({
    "256, true, stone, CLEAR_SEARCH",
    "256, false, stone, CLEAR_SEARCH",
    "256, true, '', CLOSE_SCREEN",
    "256, false, '', CLOSE_SCREEN",
    "69, true, stone, TYPE",
    "69, true, '', TYPE",
    "69, false, stone, PASS_THROUGH",
    "69, false, '', PASS_THROUGH"
  })
  void aKeyPressMeansOneThingPerStateTheSearchBoxIsIn(
      int keyCode, boolean focused, String searched, TerminalSearchBox.KeyOutcome expected) {
    final TextRenderer textRenderer = mock(TextRenderer.class);
    when(textRenderer.trimToWidth(anyString(), anyInt())).thenAnswer(call -> call.getArgument(0));
    when(textRenderer.trimToWidth(anyString(), anyInt(), anyBoolean()))
        .thenAnswer(call -> call.getArgument(0));
    final TerminalSearchBox search = new TerminalSearchBox(textRenderer, 0, 0, searched);
    search.widget().setFocused(focused);

    assertEquals(expected, search.outcomeOf(keyCode));
  }
}
