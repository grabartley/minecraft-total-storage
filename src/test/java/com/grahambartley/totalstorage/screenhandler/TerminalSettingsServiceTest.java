package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.network.NetworkSettingsPayload;
import com.grahambartley.totalstorage.network.NetworkSettingsRequestPayload;
import com.grahambartley.totalstorage.terminal.NetworkSettingsService;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class TerminalSettingsServiceTest {
  private static final ListingWindow PAGE = new ListingWindow(4, 8);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final NetworkSettingsService settings = mock(NetworkSettingsService.class);
  private final TerminalSettingsService panels = new TerminalSettingsService(settings);

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aRequestIsAnsweredWithThePageItAsksForAndRemembered() {
    final TerminalSettingsState panel = placed.opens(placed.guest());
    when(settings.viewFor(placed.guest(), PlacedTerminal.TERMINAL, PAGE, Optional.empty()))
        .thenReturn(NetworkSettingsView.pending());

    assertTrue(request(PlacedTerminal.SYNC_ID));

    assertTrue(panel.isOpen());
    assertEquals(PAGE, panel.window());
    assertAnswered();
  }

  @Test
  void aRequestNamingAnotherScreenIsIgnored() {
    final TerminalSettingsState panel = placed.opens(placed.guest());

    assertFalse(request(PlacedTerminal.SYNC_ID + 1));

    assertFalse(panel.isOpen());
    placed.packets().verifyNoInteractions();
  }

  @Test
  void aScreenShowingTheGridIsNotSentSettings() {
    placed.opens(placed.guest());

    assertFalse(panels.refresh(placed.guest()));

    placed.packets().verifyNoInteractions();
  }

  @Test
  void aCardIsSentOnlyItsOwnContainer() {
    placed.opensCardOn(PlacedTerminal.CONTAINER, placed.guest()).showing(PAGE);
    when(settings.viewFor(
            placed.guest(), PlacedTerminal.TERMINAL, PAGE, Optional.of(PlacedTerminal.CONTAINER)))
        .thenReturn(NetworkSettingsView.pending());

    assertTrue(panels.refresh(placed.guest()));

    assertAnswered();
  }

  private boolean request(int syncId) {
    return panels.request(
        placed.guest(), new NetworkSettingsRequestPayload(syncId, PAGE.offset(), PAGE.length()));
  }

  private void assertAnswered() {
    placed
        .packets()
        .verify(
            () ->
                ServerPlayNetworking.send(
                    placed.guest(),
                    new NetworkSettingsPayload(
                        PlacedTerminal.SYNC_ID, NetworkSettingsView.pending())));
  }
}
