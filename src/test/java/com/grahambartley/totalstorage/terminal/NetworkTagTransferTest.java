package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.tag.TagEditOutcome;
import com.grahambartley.totalstorage.tag.TagSetImportMode;
import com.grahambartley.totalstorage.tag.TagTransferResult;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkTagTransferTest {
  private static final NetworkTagSet CASTLE =
      NetworkTagSet.defaults().withCustomTag("castle").withItem("castle", "minecraft:stone");

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCaller owner = TerminalCaller.of(placed.owner());
  private final TerminalCaller stranger = TerminalCaller.of(placed.stranger());
  private final NetworkTagTransfer transfers = new NetworkTagTransfer();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void copyingBringsTheOtherTerminalsCustomTagsAndTheirItems() {
    SecondTerminal.placedBy(placed.owner(), placed, CASTLE);

    TagTransferResult result = copyAs(owner, TagSetImportMode.MERGE);

    assertTrue(result.isChange());
    assertEquals(1, result.imported());
    assertEquals(
        Set.of("minecraft:stone"), placed.settings().tags().byId("castle").orElseThrow().items());
  }

  @ParameterizedTest(name = "{0} keeps the tag the terminal already had: {1}")
  @CsvSource({"MERGE, true", "REPLACE, false"})
  void onlyMergingKeepsTheTagsTheTerminalAlreadyHad(TagSetImportMode mode, boolean kept) {
    placed.configure(settings -> settings.withTags(settings.tags().withCustomTag("harbour")));
    SecondTerminal.placedBy(placed.owner(), placed, CASTLE);

    copyAs(owner, mode);

    assertTrue(placed.settings().tags().byId("castle").isPresent());
    assertEquals(kept, placed.settings().tags().byId("harbour").isPresent());
  }

  @ParameterizedTest
  @EnumSource(TagSetImportMode.class)
  void aTerminalThePlayerCannotAdministerIsNeverLiftedFrom(TagSetImportMode mode) {
    SecondTerminal.placedBy(placed.stranger(), placed, CASTLE);

    assertEquals(TagEditOutcome.DENIED, copyAs(owner, mode).outcome());
    placed.assertNothingWritten();
  }

  @ParameterizedTest
  @EnumSource(TagSetImportMode.class)
  void aTerminalThePlayerCannotAdministerIsNeverWrittenTo(TagSetImportMode mode) {
    SecondTerminal.placedBy(placed.stranger(), placed, CASTLE);

    assertEquals(TagEditOutcome.DENIED, copyAs(stranger, mode).outcome());
    placed.assertNothingWritten();
  }

  @Test
  void theTagsOfATerminalAreReadOnlyByWhoeverMayAdministerIt() {
    SecondTerminal.placedBy(placed.stranger(), placed, CASTLE);

    assertEquals(
        Optional.of(CASTLE), transfers.read(placed.world(), SecondTerminal.POSITION, stranger));
    assertEquals(Optional.empty(), transfers.read(placed.world(), SecondTerminal.POSITION, owner));
  }

  @Test
  void aTerminalInAnUnloadedChunkIsTreatedAsMissing() {
    SecondTerminal.placedBy(placed.owner(), placed, CASTLE);
    SecondTerminal.chunksLoaded(placed, false);

    assertEquals(TagEditOutcome.NO_TERMINAL, copyAs(owner, TagSetImportMode.MERGE).outcome());
    placed.assertNothingWritten();
  }

  private TagTransferResult copyAs(TerminalCaller caller, TagSetImportMode mode) {
    return transfers.copy(
        placed.world(), PlacedTerminal.TERMINAL, SecondTerminal.POSITION, caller, mode);
  }
}
