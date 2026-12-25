package com.grahambartley.totalstorage.command;

import static com.grahambartley.totalstorage.command.TerminalCommandLine.CONSOLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.ContainerNameRule;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerNameCommandTest {
  private static final String NAME = "name 4 64 3";

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCommandLine line = new TerminalCommandLine(placed);

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "terminal name {0}")
  @ValueSource(strings = {"set Loot", "clear"})
  void nobodyButTheOwnerMayChangeAName(String edit) {
    named("Ores");

    for (final ServerPlayerEntity asking : List.of(placed.stranger(), placed.guest())) {
      assertEquals(0, line.run(asking, NAME + " " + edit));
      line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    }
    placed.assertNothingWritten();
  }

  @ParameterizedTest(name = "terminal name {0}")
  @ValueSource(strings = {"", " set Ores", " clear"})
  void aPlaceWithNoTerminalIsReported(String edit) {
    assertEquals(0, line.runAt(PlacedTerminal.NO_TERMINAL, CONSOLE, NAME + edit));
    line.assertReplies(CommandMessages.noTerminalAt(PlacedTerminal.NO_TERMINAL));
  }

  @Test
  void theOwnerNamesAContainerAndClearsTheNameAgain() {
    assertEquals(1, line.run(placed.owner(), NAME + " set Ore wall"));
    line.assertReplies(ContainerMessages.containerNameSet(PlacedTerminal.CONTAINER, "Ore wall"));
    assertEquals("Ore wall", placed.settings().nameFor(PlacedTerminal.CONTAINER));

    assertEquals(1, line.run(placed.owner(), NAME + " clear"));
    line.assertReplies(ContainerMessages.containerNameCleared(PlacedTerminal.CONTAINER));
    assertEquals("", placed.settings().nameFor(PlacedTerminal.CONTAINER));
  }

  @Test
  void theConsoleNamesAnyContainer() {
    assertEquals(1, line.run(CONSOLE, NAME + " set Ores"));

    assertEquals("Ores", placed.settings().nameFor(PlacedTerminal.CONTAINER));
  }

  @Test
  void theNameAContainerAlreadyHasIsReportedAsUnchanged() {
    named("Ores");

    assertEquals(0, line.run(placed.owner(), NAME + " set Ores"));

    line.assertReplies(ContainerMessages.containerNameUnchanged(PlacedTerminal.CONTAINER));
    placed.assertNothingWritten();
  }

  @Test
  void aNameWithNothingReadableInItIsRefused() {
    assertEquals(0, line.run(placed.owner(), NAME + " set \u0007"));

    line.assertReplies(ContainerMessages.containerNameRefused(ContainerNameRule.MAX_LENGTH));
    placed.assertNothingWritten();
  }

  @Test
  void aContainerOutOfReachIsRefused() {
    assertEquals(0, line.run(CONSOLE, "name 40 64 3 set Ores"));

    line.assertReplies(
        CommandMessages.containerNotReached(PlacedTerminal.TERMINAL, PlacedTerminal.OUT_OF_REACH));
    placed.assertNothingWritten();
  }

  @Test
  void anyoneCanReadWhatAContainerIsCalled() {
    assertEquals(0, line.run(placed.stranger(), NAME));
    line.assertReplies(ContainerMessages.containerUnnamed(PlacedTerminal.CONTAINER));

    named("Ores");
    assertEquals(1, line.run(placed.stranger(), NAME));
    line.assertReplies(ContainerMessages.containerName(PlacedTerminal.CONTAINER, "Ores"));
  }

  private void named(String name) {
    placed.configure(
        settings ->
            settings.withContainers(
                settings
                    .containers()
                    .with(
                        PlacedTerminal.CONTAINER,
                        settings.assignmentFor(PlacedTerminal.CONTAINER).withName(name))));
  }
}
