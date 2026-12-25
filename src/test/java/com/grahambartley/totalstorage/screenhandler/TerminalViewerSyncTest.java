package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class TerminalViewerSyncTest {
  private final PlacedTerminal placed = new PlacedTerminal();

  @BeforeEach
  void showTheTerminalToTwoPlayers() {
    OpenTerminalScreen.shownTo(placed.owner());
    OpenTerminalScreen.shownTo(placed.guest());
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void everyPlayerShowingTheTerminalIsFound() {
    assertEquals(2, playersOn().size());
  }

  @Test
  void aPlayerWhoseScreenIsGoneIsPassedOverAndForgotten() {
    placed.guest().currentScreenHandler = null;

    assertEquals(List.of(placed.owner()), playersOn());

    assertTrue(isViewing(placed.owner()));
    assertFalse(isViewing(placed.guest()));
  }

  private List<ServerPlayerEntity> playersOn() {
    return TerminalViewerSync.playersOn(placed.server(), PlacedTerminal.ADDRESS);
  }

  private static boolean isViewing(ServerPlayerEntity player) {
    return TerminalAccessControl.viewers().isViewing(PlacedTerminal.ADDRESS, player.getUuid());
  }
}
