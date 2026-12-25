package com.grahambartley.totalstorage.command;

import static com.grahambartley.totalstorage.command.TerminalCommandLine.CONSOLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import java.util.Set;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalAccessCommandTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCommandLine line = new TerminalCommandLine(placed);

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "terminal {0}")
  @ValueSource(strings = {"access open", "trust", "trust Stranger", "untrust Guest"})
  void nobodyButTheOwnerMayChangeOrReadWhoGetsIn(String command) {
    for (final ServerPlayerEntity asking : List.of(placed.stranger(), placed.guest())) {
      assertEquals(0, line.run(asking, command));
      line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    }
    placed.assertNothingWritten();
  }

  @ParameterizedTest(name = "terminal {0}")
  @ValueSource(strings = {"access", "access open", "trust", "trust Stranger", "untrust Guest"})
  void aPlaceWithNoTerminalIsReported(String command) {
    assertEquals(0, line.runAt(PlacedTerminal.NO_TERMINAL, CONSOLE, command));
    line.assertReplies(CommandMessages.noTerminalAt(PlacedTerminal.NO_TERMINAL));
  }

  @Test
  void theOwnerSetsTheAccessMode() {
    assertEquals(1, line.run(placed.owner(), "access open"));

    assertEquals(TerminalAccessMode.OPEN, placed.settings().accessMode());
    line.assertReplies(
        CommandMessages.terminalAccessModeSet(PlacedTerminal.TERMINAL, TerminalAccessMode.OPEN));
  }

  @Test
  void theConsoleSetsTheAccessModeOfAnyTerminal() {
    assertEquals(1, line.run(CONSOLE, "access owner"));

    assertEquals(TerminalAccessMode.OWNER, placed.settings().accessMode());
  }

  @Test
  void theAccessModeATerminalIsAlreadyInIsReportedAsUnchanged() {
    assertEquals(0, line.run(placed.owner(), "access trusted"));

    line.assertReplies(
        CommandMessages.terminalAccessModeUnchanged(
            PlacedTerminal.TERMINAL, TerminalAccessMode.TRUSTED));
    placed.assertNothingWritten();
  }

  @Test
  void anAccessModeThatIsNotOneIsRefused() {
    assertEquals(0, line.run(placed.owner(), "access everybody"));

    line.assertReplies(CommandMessages.unknownAccessMode("everybody", "owner, trusted, open"));
    placed.assertNothingWritten();
  }

  @Test
  void anyoneCanReadWhichModeATerminalIsIn() {
    assertEquals(1, line.run(placed.stranger(), "access"));

    line.assertReplies(
        CommandMessages.terminalAccessMode(PlacedTerminal.TERMINAL, TerminalAccessMode.TRUSTED));
  }

  @Test
  void theOwnerTrustsAPlayerByName() {
    assertEquals(1, line.run(placed.owner(), "trust Stranger"));

    assertEquals(
        Set.of(placed.guest().getUuid(), placed.stranger().getUuid()), placed.settings().trusted());
    line.assertReplies(CommandMessages.terminalTrusted("Stranger", PlacedTerminal.TERMINAL));
  }

  @Test
  void theOwnerTakesAPlayerOffTheTrustList() {
    assertEquals(1, line.run(placed.owner(), "untrust Guest"));

    assertEquals(Set.of(), placed.settings().trusted());
    line.assertReplies(CommandMessages.terminalUntrusted("Guest", PlacedTerminal.TERMINAL));
  }

  @Test
  void aTrustEditThatChangesNothingSaysSo() {
    assertEquals(0, line.run(placed.owner(), "trust Guest"));
    line.assertReplies(CommandMessages.terminalAlreadyTrusted("Guest", PlacedTerminal.TERMINAL));

    assertEquals(0, line.run(placed.owner(), "untrust Stranger"));
    line.assertReplies(CommandMessages.terminalNotTrusted("Stranger", PlacedTerminal.TERMINAL));

    placed.assertNothingWritten();
  }

  @Test
  void theOwnerReadsTheTrustList() {
    assertEquals(1, line.run(placed.owner(), "trust"));
    line.assertReplies(
        CommandMessages.terminalTrustHeader(PlacedTerminal.TERMINAL),
        CommandMessages.terminalTrustEntry("Guest"));

    line.run(placed.owner(), "untrust Guest");

    assertEquals(0, line.run(placed.owner(), "trust"));
    line.assertReplies(CommandMessages.terminalTrustEmpty(PlacedTerminal.TERMINAL));
  }
}
