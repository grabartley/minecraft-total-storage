package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.access.TrustEditOutcome;
import com.grahambartley.totalstorage.listing.ListingRow;
import com.grahambartley.totalstorage.tag.TagNameOutcome;
import com.grahambartley.totalstorage.tag.TagNameRule;
import java.util.Arrays;
import java.util.List;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalScreenTextTest {
  private static String keyOf(Text line) {
    return ((TranslatableTextContent) line.getContent()).getKey();
  }

  @DisplayName("every line the screen shows lives under the one prefix")
  @ParameterizedTest(name = "{0} becomes {1}")
  @CsvSource({
    "total, screen.total-storage.terminal.total",
    "containers, screen.total-storage.terminal.containers",
    "empty.network, screen.total-storage.terminal.empty.network",
    "offline, screen.total-storage.terminal.offline",
  })
  void buildsTheKeyFromTheSharedPrefix(String suffix, String expected) {
    assertEquals(expected, keyOf(TerminalScreenText.of(suffix)));
  }

  @Test
  void aLineCarriesWhateverItWasGivenToFillIn() {
    Text line = TerminalScreenText.of("total", "1,024");

    assertTrue(
        Arrays.asList(((TranslatableTextContent) line.getContent()).getArgs()).contains("1,024"));
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "BLANK, blank",
    "ILLEGAL_CHARACTER, illegal",
    "DUPLICATE, duplicate",
    "PRESET_COLLISION, preset"
  })
  void eachRefusalNamesItsReason(TagNameOutcome outcome, String reason) {
    final TranslatableTextContent content =
        (TranslatableTextContent) TerminalScreenText.tagNameRefusal(outcome).getContent();

    assertEquals("screen.total-storage.terminal.tags.name.refused." + reason, content.getKey());
    assertEquals(0, content.getArgs().length);
  }

  @Test
  void anAcceptedNameHasNoRefusalToShow() {
    assertThrows(
        IllegalArgumentException.class, () -> TerminalScreenText.tagNameRefusal(TagNameOutcome.OK));
  }

  @Test
  void aNameThatIsTooLongSaysHowLongANameMayBe() {
    final TranslatableTextContent content =
        (TranslatableTextContent)
            TerminalScreenText.tagNameRefusal(TagNameOutcome.TOO_LONG).getContent();

    assertEquals("screen.total-storage.terminal.tags.name.refused.too_long", content.getKey());
    assertArrayEquals(new Object[] {TagNameRule.MAX_LENGTH}, content.getArgs());
  }

  @Test
  void anUnknownNameIsRefusedWithTheSameMessageTheTrustCommandGives() {
    assertEquals(
        "argument.player.unknown",
        keyOf(TerminalScreenText.trustRefusal(TrustEditOutcome.UNKNOWN_PLAYER, "Alex")));
  }

  @ParameterizedTest
  @CsvSource({
    "ALREADY_TRUSTED, screen.total-storage.terminal.settings.trusted.already",
    "NOT_TRUSTED, screen.total-storage.terminal.settings.trusted.missing"
  })
  void aRefusalAboutTheListNamesThePlayer(TrustEditOutcome outcome, String key) {
    TranslatableTextContent content =
        (TranslatableTextContent) TerminalScreenText.trustRefusal(outcome, "Alex").getContent();

    assertEquals(key, content.getKey());
    assertEquals("Alex", content.getArgs()[0]);
  }

  @ParameterizedTest
  @EnumSource(
      value = TrustEditOutcome.class,
      names = {"ADDED", "REMOVED", "DENIED"})
  void anOutcomeThePromptDoesNotShowHasNoText(TrustEditOutcome outcome) {
    assertTrue(TerminalScreenText.trustRefusal(outcome, "Alex").getString().isEmpty());
  }

  @Test
  void oneMatchingItemIsNotOfferedAsAPluralBulkAction() {
    assertEquals(
        TerminalScreenText.of("tags.assign.bulk.one").getString(),
        TerminalScreenText.tagBulkHint(1).getString());
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 2, 40})
  void anyOtherMatchingCountIsOfferedWithItsNumber(int matching) {
    assertEquals(
        TerminalScreenText.of("tags.assign.bulk", matching).getString(),
        TerminalScreenText.tagBulkHint(matching).getString());
  }

  private static List<Object> argumentsOf(Text line) {
    return Arrays.asList(((TranslatableTextContent) line.getContent()).getArgs());
  }

  @Test
  void theTooltipCarriesTheRealFigureRatherThanTheCompactedOne() {
    List<Text> lines =
        TerminalScreenText.listingDetails(new ListingRow<>("cobblestone", 12_399L, 1));

    assertEquals(1, lines.size());
    assertEquals("screen.total-storage.terminal.total", keyOf(lines.get(0)));
    assertTrue(
        argumentsOf(lines.get(0)).contains("12,399"),
        "The exact total should be the argument, got " + argumentsOf(lines.get(0)));
  }

  @DisplayName("how many containers hold it is only said when it is worth saying")
  @ParameterizedTest(name = "{0} containers produces {1} lines")
  @CsvSource({"0, 1", "1, 1", "2, 2", "12, 2"})
  void namesTheContainersOnlyWhenThereIsMoreThanOne(int providerCount, int expectedLines) {
    List<Text> lines =
        TerminalScreenText.listingDetails(new ListingRow<>("cobblestone", 300L, providerCount));

    assertEquals(expectedLines, lines.size());
  }

  @Test
  void aSpreadStackNamesHowManyContainersHoldIt() {
    List<Text> lines = TerminalScreenText.listingDetails(new ListingRow<>("cobblestone", 300L, 12));

    assertEquals("screen.total-storage.terminal.containers", keyOf(lines.get(1)));
    assertTrue(
        argumentsOf(lines.get(1)).contains(12),
        "The container count should be the argument, got " + argumentsOf(lines.get(1)));
  }

  @Test
  void aRowThatIsNotThereIsRefusedRatherThanDrawnAsBlankLines() {
    assertThrows(NullPointerException.class, () -> TerminalScreenText.listingDetails(null));
  }
}
