package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.ContainerNameRule;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.lwjgl.glfw.GLFW;

class ContainerNameEntryTest {
  private static ContainerNameEntry typing(String text) {
    ContainerNameEntry entry = new ContainerNameEntry("");
    for (char character : text.toCharArray()) {
      entry.append(character);
    }
    return entry;
  }

  @Test
  void anEntryStartsFromTheNameTheContainerAlreadyHas() {
    assertEquals("Potions", new ContainerNameEntry("  Potions  ").text());
  }

  @Test
  void aSpaceBetweenWordsIsKept() {
    assertEquals("Ores and ingots", typing("Ores and ingots").text());
  }

  static Stream<Arguments> refusedCharacters() {
    return Stream.of(
        Arguments.of("a leading space", "", ' '),
        Arguments.of("a second space in a row", "Ores ", ' '),
        Arguments.of("a control character", "Ores", '\n'),
        Arguments.of(
            "a character past the length bound", "x".repeat(ContainerNameRule.MAX_LENGTH), 'x'));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("refusedCharacters")
  void aCharacterTheNameCannotTakeIsRefusedAndLeavesTheFieldAlone(
      String what, String before, char typed) {
    final ContainerNameEntry entry = typing(before);

    assertFalse(entry.append(typed));
    assertEquals(before, entry.text());
  }

  @Test
  void aTrailingSpaceIsTrimmedOffTheNameThatIsSent() {
    assertEquals("Ores", typing("Ores ").name());
  }

  @Test
  void anEmptyFieldSendsAnEmptyNameSoTheNameIsTakenOff() {
    assertEquals("", new ContainerNameEntry("").name());
  }

  static Stream<Arguments> keys() {
    return Stream.of(
        Arguments.of(
            "enter with nothing typed, which clears the name",
            "",
            GLFW.GLFW_KEY_ENTER,
            false,
            PromptKey.CONFIRM),
        Arguments.of("escape", "Potions", GLFW.GLFW_KEY_ESCAPE, false, PromptKey.CANCEL),
        Arguments.of(
            "backspace on an empty field", "", GLFW.GLFW_KEY_BACKSPACE, false, PromptKey.REFUSED),
        Arguments.of("select all on an empty field", "", GLFW.GLFW_KEY_A, true, PromptKey.REFUSED));
  }

  @ParameterizedTest(name = "{0}: {4}")
  @MethodSource("keys")
  void eachKeyEndsTheEntryOrSaysItDidNothing(
      String what, String name, int keyCode, boolean selectAllHeld, PromptKey outcome) {
    assertEquals(outcome, new ContainerNameEntry(name).keyPressed(keyCode, selectAllHeld));
  }

  @Test
  void selectingAllThenTypingReplacesTheWholeName() {
    ContainerNameEntry entry = new ContainerNameEntry("Potions");

    assertEquals(PromptKey.HANDLED, entry.keyPressed(GLFW.GLFW_KEY_A, true));
    assertTrue(entry.append('O'));
    assertEquals("O", entry.text());
  }
}
