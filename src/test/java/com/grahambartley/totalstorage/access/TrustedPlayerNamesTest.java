package com.grahambartley.totalstorage.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TrustedPlayerNamesTest {
  private static final UUID UNKNOWN = UUID.fromString("00000000-0000-0000-0000-0000000000d4");

  private final PlacedTerminal placed = new PlacedTerminal();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aPlayerTheServerRemembersIsShownByName() {
    assertEquals("Guest", TrustedPlayerNames.nameOf(placed.server(), placed.guest().getUuid()));
  }

  @Test
  void aPlayerTheServerCannotNameIsShownByTheirUuid() {
    assertEquals(UNKNOWN.toString(), TrustedPlayerNames.nameOf(placed.server(), UNKNOWN));
    assertEquals(UNKNOWN.toString(), TrustedPlayerNames.nameOf(null, UNKNOWN));
  }

  @Test
  void aPlayerWhoIsOnlineIsFoundByName() {
    when(placed.server().getPlayerManager().getPlayer("Visitor")).thenReturn(placed.stranger());

    assertEquals(
        Optional.of(placed.stranger().getUuid()),
        TrustedPlayerNames.find(placed.server(), "Visitor"));
  }

  @Test
  void aPlayerWhoHasLeftIsFoundByTheNameTheServerRemembers() {
    assertEquals(
        Optional.of(placed.guest().getUuid()), TrustedPlayerNames.find(placed.server(), "Guest"));
  }

  @Test
  void aNameTheServerHasNeverSeenFindsNobody() {
    assertEquals(Optional.empty(), TrustedPlayerNames.find(placed.server(), "Nobody"));
    assertEquals(Optional.empty(), TrustedPlayerNames.find(null, "Guest"));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   "})
  void aBlankNameIsNeverLookedUp(String name) {
    when(placed.server().getPlayerManager().getPlayer(name)).thenReturn(placed.guest());

    assertEquals(Optional.empty(), TrustedPlayerNames.find(placed.server(), name));
  }
}
