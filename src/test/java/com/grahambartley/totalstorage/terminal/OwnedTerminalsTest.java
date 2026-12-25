package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class OwnedTerminalsTest {
  private static final OwnedTerminal FIRST = new OwnedTerminal(PlacedTerminal.TERMINAL, 0);
  private static final OwnedTerminal SECOND = new OwnedTerminal(SecondTerminal.POSITION, 1);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCaller owner = TerminalCaller.of(placed.owner());

  @BeforeEach
  void placeASecondTerminal() {
    SecondTerminal.placedBy(
        placed.owner(), placed, NetworkTagSet.defaults().withCustomTag("castle"));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void theTerminalBeingLookedAtIsNeverOfferedAsASourceOfItsOwnTags() {
    assertEquals(
        List.of(SECOND), OwnedTerminals.copyableBy(placed.world(), owner, PlacedTerminal.TERMINAL));
    assertEquals(
        List.of(FIRST), OwnedTerminals.copyableBy(placed.world(), owner, SecondTerminal.POSITION));
  }

  @Test
  void theNearestTerminalIsOfferedFirst() {
    assertEquals(
        List.of(SECOND, FIRST),
        OwnedTerminals.copyableBy(placed.world(), owner, SecondTerminal.POSITION.south()));
    assertEquals(
        List.of(FIRST, SECOND),
        OwnedTerminals.copyableBy(placed.world(), owner, PlacedTerminal.TERMINAL.north()));
  }

  @Test
  void aTerminalThePlayerMayOnlyOpenIsNotOffered() {
    assertEquals(
        List.of(),
        OwnedTerminals.copyableBy(
            placed.world(), TerminalCaller.of(placed.guest()), SecondTerminal.POSITION));
  }

  @Test
  void aTerminalInAnUnloadedChunkIsNotOffered() {
    SecondTerminal.chunksLoaded(placed, false);

    assertEquals(
        List.of(), OwnedTerminals.copyableBy(placed.world(), owner, PlacedTerminal.TERMINAL));
  }
}
