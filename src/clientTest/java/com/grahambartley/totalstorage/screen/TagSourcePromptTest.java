package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.terminal.OwnedTerminal;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TagSourcePromptTest {
  private static final OwnedTerminal FIRST = new OwnedTerminal(new BlockPos(1, 1, 1), 2);
  private static final OwnedTerminal SECOND = new OwnedTerminal(new BlockPos(2, 2, 2), 3);
  private static final List<OwnedTerminal> BOTH = List.of(FIRST, SECOND);

  @Test
  void aFreshPromptIsClosedAndArmedAtNothing() {
    final TagSourcePrompt prompt = new TagSourcePrompt();

    assertFalse(prompt.isOpen());
    assertFalse(prompt.isArmed(FIRST));
  }

  @Test
  void openingShowsThePromptAndClosingHidesItAgain() {
    final TagSourcePrompt prompt = new TagSourcePrompt();

    prompt.open();
    assertTrue(prompt.isOpen());

    prompt.close();
    assertFalse(prompt.isOpen());
  }

  @Test
  void armingOneSourceLeavesEveryOtherSourceUnarmed() {
    final TagSourcePrompt prompt = new TagSourcePrompt();
    prompt.open();

    prompt.armForReplace(FIRST);

    assertTrue(prompt.isArmed(FIRST));
    assertFalse(prompt.isArmed(SECOND));
  }

  @Test
  void aPromptThatClosesForgetsWhatWasArmedForReplacement() {
    final TagSourcePrompt prompt = new TagSourcePrompt();
    prompt.open();
    prompt.armForReplace(FIRST);

    prompt.close();
    prompt.open();

    assertFalse(prompt.isArmed(FIRST));
  }

  @Test
  void disarmingClearsTheArmedSource() {
    final TagSourcePrompt prompt = new TagSourcePrompt();
    prompt.open();
    prompt.armForReplace(FIRST);

    prompt.disarm();

    assertFalse(prompt.isArmed(FIRST));
  }

  @Test
  void nothingIsEverArmedByAnAbsentSource() {
    final TagSourcePrompt prompt = new TagSourcePrompt();
    prompt.open();

    assertFalse(prompt.isArmed(null));
  }

  static Stream<Arguments> points() {
    final int inside = TagPromptLayout.LIST.left() + 1;
    return Stream.of(
        Arguments.of("the first row", BOTH, inside, 0, FIRST),
        Arguments.of("the second row", BOTH, inside, 1, SECOND),
        Arguments.of("beside the rows", BOTH, TagPromptLayout.LIST.left() - 5, 0, null),
        Arguments.of("a row past the end of the list", List.of(FIRST), inside, 1, null));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("points")
  void aPointNamesTheSourceOnTheRowUnderItAndNothingElsewhere(
      String what, List<OwnedTerminal> sources, int x, int row, OwnedTerminal expected) {
    final TagSourcePrompt prompt = new TagSourcePrompt();
    prompt.open();
    prompt.fit(sources);

    assertEquals(expected, prompt.sourceAt(sources, x, TagPromptLayout.LIST.rowY(row) + 1));
  }
}
