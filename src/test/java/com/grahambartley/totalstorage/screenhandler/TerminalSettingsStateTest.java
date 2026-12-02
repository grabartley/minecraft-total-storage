package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.listing.ListingWindow;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class TerminalSettingsStateTest {
  @Test
  void aTerminalsPanelIsFocusedOnNoContainer() {
    assertEquals(Optional.empty(), new TerminalSettingsState().focus());
  }

  @Test
  void aCardsPanelStaysFocusedOnItsContainerWhateverWindowIsAsked() {
    BlockPos chest = new BlockPos(3, 64, -9);
    TerminalSettingsState state = TerminalSettingsState.focusedOn(chest);

    state.showing(new ListingWindow(4, 8));

    assertEquals(Optional.of(chest), state.focus());
    assertTrue(state.isOpen());
  }

  @Test
  void aPanelNobodyHasOpenedIsNotPushedTo() {
    assertFalse(new TerminalSettingsState().isOpen());
  }

  @Test
  void showingThePanelIsWhatOpensIt() {
    TerminalSettingsState state = new TerminalSettingsState();

    state.showing(new ListingWindow(4, 8));

    assertTrue(state.isOpen());
    assertEquals(4, state.window().offset());
    assertEquals(8, state.window().length());
  }

  @Test
  void aSectionWantingNoRowsStillCountsAsOpen() {
    TerminalSettingsState state = new TerminalSettingsState();

    state.showing(null);

    assertTrue(state.isOpen());
    assertEquals(ListingWindow.EMPTY, state.window());
  }
}
