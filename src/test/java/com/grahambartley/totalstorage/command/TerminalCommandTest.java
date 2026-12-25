package com.grahambartley.totalstorage.command;

import static com.grahambartley.totalstorage.command.TerminalCommandLine.CONSOLE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.TerminalRadius;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalCommandTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCommandLine line = new TerminalCommandLine(placed);

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void nobodyButTheOwnerMaySetTheRadius() {
    for (final ServerPlayerEntity asking : List.of(placed.stranger(), placed.guest())) {
      assertEquals(0, line.run(asking, "radius 5"));
      line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    }
    placed.assertNothingWritten();
    placed.assertScans(0);
  }

  @ParameterizedTest(name = "terminal {0}")
  @ValueSource(strings = {"radius", "radius 5"})
  void aPlaceWithNoTerminalIsReported(String command) {
    assertEquals(0, line.runAt(PlacedTerminal.NO_TERMINAL, CONSOLE, command));
    line.assertReplies(CommandMessages.noTerminalAt(PlacedTerminal.NO_TERMINAL));
  }

  @Test
  void theOwnerSetsTheRadiusAndIsShownWhatItReaches() {
    assertEquals(5, line.run(placed.owner(), "radius 5"));

    assertEquals(5, placed.settings().radius());
    line.assertReplies(
        CommandMessages.terminalRadiusSet(PlacedTerminal.TERMINAL, new TerminalRadius(5, 5)));
    placed.packets().verify(() -> ServerPlayNetworking.send(eq(placed.owner()), any()));
  }

  @Test
  void theConsoleSetsTheRadiusOfAnyTerminal() {
    assertEquals(5, line.run(CONSOLE, "radius 5"));

    assertEquals(5, placed.settings().radius());
  }

  @Test
  void aRadiusOverTheServerMaximumIsStoredAsTheMaximum() {
    assertEquals(PlacedTerminal.SERVER_MAXIMUM, line.run(placed.owner(), "radius 64"));

    assertEquals(PlacedTerminal.SERVER_MAXIMUM, placed.settings().radius());
  }

  @Test
  void anyoneCanReadTheRadius() {
    assertEquals(8, line.run(placed.stranger(), "radius"));
  }

  @Test
  void aRadiusTheServerHoldsDownIsReadAsWhatItReaches() {
    placed.serverMaximum(4);

    assertEquals(4, line.run(placed.stranger(), "radius"));
  }
}
