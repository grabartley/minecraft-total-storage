package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.lwjgl.glfw.GLFW;

class PromptEntryBufferTest {
  @ParameterizedTest
  @NullAndEmptySource
  void abufferWithNothingInItReadsAsEmpty(String initial) {
    final PromptEntryBuffer buffer = new PromptEntryBuffer(initial);

    assertEquals("", buffer.text());
    assertTrue(buffer.isEmpty());
  }

  @Test
  void abufferKeepsWhateverItWasGiven() {
    assertEquals("Base Kit", new PromptEntryBuffer("Base Kit").text());
  }

  @Test
  void aCandidateAppendsUntilTheWholeTextIsSelected() {
    final PromptEntryBuffer buffer = new PromptEntryBuffer("12");

    assertEquals("124", buffer.candidate('4'));

    buffer.selectAll();

    assertEquals("4", buffer.candidate('4'));
  }

  @Test
  void acceptingTextEndsTheSelection() {
    final PromptEntryBuffer buffer = new PromptEntryBuffer("12");

    buffer.selectAll();
    buffer.accept("4");

    assertFalse(buffer.isReplacing());
    assertEquals("44", buffer.candidate('4'));
  }

  @Test
  void acceptingNothingLeavesAnEmptyBufferRatherThanANull() {
    final PromptEntryBuffer buffer = new PromptEntryBuffer("12");

    buffer.accept(null);

    assertEquals("", buffer.text());
  }

  @Test
  void backspaceClearsAWholeSelectionAndOtherwiseOneCharacter() {
    final PromptEntryBuffer selected = new PromptEntryBuffer("12");
    selected.selectAll();

    assertTrue(selected.backspace());
    assertEquals("", selected.text());
    assertFalse(selected.isReplacing());

    final PromptEntryBuffer plain = new PromptEntryBuffer("12");

    assertTrue(plain.backspace());
    assertEquals("1", plain.text());
  }

  @Test
  void backspaceOnNothingChangesNothing() {
    assertFalse(new PromptEntryBuffer("").backspace());
  }

  @Test
  void thereIsNothingToSelectInAnEmptyBuffer() {
    assertFalse(new PromptEntryBuffer("").selectAll());
    assertTrue(new PromptEntryBuffer("12").selectAll());
  }

  @ParameterizedTest
  @CsvSource({
    "256, 12, true, CANCEL",
    "256, '', false, CANCEL",
    "257, 12, true, CONFIRM",
    "335, 12, true, CONFIRM",
    "257, 12, false, REFUSED",
    "335, 12, false, REFUSED",
    "259, 12, true, HANDLED",
    "259, '', true, REFUSED",
    "69, 12, true, HANDLED",
    "65, '', true, HANDLED"
  })
  void eachKeyEndsThePromptEditsTheTextOrIsKeptFromTheScreenBehind(
      int keyCode, String text, boolean ready, PromptKey outcome) {
    assertEquals(outcome, new PromptEntryBuffer(text).keyPressed(keyCode, false, ready));
  }

  @ParameterizedTest
  @CsvSource({"2, true", "8, true", "3, true", "0, false", "1, false", "4, false"})
  void selectAllIsHeldWithControlOrCommand(int modifiers, boolean held) {
    assertEquals(held, PromptEntryBuffer.isSelectAllHeld(modifiers));
  }

  @ParameterizedTest
  @CsvSource({"12, HANDLED, true", "'', REFUSED, false"})
  void selectAllNeedsSomethingToSelect(String text, PromptKey outcome, boolean replacing) {
    final PromptEntryBuffer buffer = new PromptEntryBuffer(text);

    assertEquals(outcome, buffer.keyPressed(GLFW.GLFW_KEY_A, true, true));
    assertEquals(replacing, buffer.isReplacing());
  }
}
