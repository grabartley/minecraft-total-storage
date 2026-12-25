package com.grahambartley.totalstorage.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalTrustServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalAccessService access = mock(TerminalAccessService.class);
  private final TerminalTrustService trust = new TerminalTrustService(access);

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aPlayerTheServerKnowsIsTrustedByName() {
    assertEquals(
        TrustEditOutcome.ADDED,
        trust.trustNamed(placed.world(), PlacedTerminal.TERMINAL, "Stranger"));

    assertEquals(
        Set.of(placed.guest().getUuid(), placed.stranger().getUuid()), placed.settings().trusted());
  }

  @Test
  void aTrustedPlayerIsTakenOffByNameHoweverItIsTyped() {
    assertEquals(
        TrustEditOutcome.REMOVED,
        trust.untrustNamed(placed.world(), PlacedTerminal.TERMINAL, "gUEST"));

    assertEquals(Set.of(), placed.settings().trusted());
    verify(access).revokeLostAccess(placed.world(), PlacedTerminal.TERMINAL);
  }

  @ParameterizedTest(name = "trusting {0} gives {1}")
  @CsvSource({"Guest, ALREADY_TRUSTED", "Nobody, UNKNOWN_PLAYER"})
  void trustingAPlayerWhoCannotBeAddedWritesNothing(String name, TrustEditOutcome expected) {
    assertEquals(expected, trust.trustNamed(placed.world(), PlacedTerminal.TERMINAL, name));
    assertNothingChanged();
  }

  @ParameterizedTest(name = "untrusting {0}")
  @NullSource
  @ValueSource(strings = {"Stranger", "Nobody"})
  void untrustingAPlayerWhoIsNotOnTheListWritesNothing(String name) {
    assertEquals(
        TrustEditOutcome.NOT_TRUSTED,
        trust.untrustNamed(placed.world(), PlacedTerminal.TERMINAL, name));
    assertNothingChanged();
  }

  @Test
  void aChangeOfAccessModeIsStoredAndShutsOutWhoeverItLocksOut() {
    assertTrue(
        trust.setAccessMode(placed.world(), PlacedTerminal.TERMINAL, TerminalAccessMode.OWNER));

    assertEquals(TerminalAccessMode.OWNER, placed.settings().accessMode());
    verify(access).revokeLostAccess(placed.world(), PlacedTerminal.TERMINAL);
  }

  @Test
  void theAccessModeATerminalIsAlreadyInWritesNothing() {
    assertFalse(
        trust.setAccessMode(placed.world(), PlacedTerminal.TERMINAL, TerminalAccessMode.TRUSTED));
    assertNothingChanged();
  }

  @Test
  void aPlaceWithNoTerminalHasNothingToChange() {
    assertFalse(
        trust.setAccessMode(placed.world(), PlacedTerminal.NO_TERMINAL, TerminalAccessMode.OPEN));
    assertFalse(
        trust.trust(placed.world(), PlacedTerminal.NO_TERMINAL, placed.stranger().getUuid()));
    assertNothingChanged();
  }

  private void assertNothingChanged() {
    placed.assertNothingWritten();
    verify(access, never()).revokeLostAccess(placed.world(), PlacedTerminal.TERMINAL);
  }
}
