package com.grahambartley.totalstorage.command;

import static com.grahambartley.totalstorage.command.TerminalCommandLine.CONSOLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.network.ContainerHighlightPayload;
import com.grahambartley.totalstorage.operation.ExpensiveOperation;
import com.grahambartley.totalstorage.operation.OperationMessages;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerHighlightService;
import com.grahambartley.totalstorage.terminal.HighlightedContainer;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.RoleTally;
import com.grahambartley.totalstorage.terminal.TerminalRadius;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalNetworkCommandTest {
  private static final String ROLE = "role 4 64 3";

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCommandLine line = new TerminalCommandLine(placed);

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "terminal {0}")
  @ValueSource(strings = {ROLE + " excluded", "rescan"})
  void nobodyButTheOwnerMayChangeTheNetwork(String command) {
    for (final ServerPlayerEntity asking : List.of(placed.stranger(), placed.guest())) {
      assertEquals(0, line.run(asking, command));
      line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    }
    placed.assertNothingWritten();
    placed.assertScans(0);
  }

  @ParameterizedTest(name = "terminal {0}")
  @ValueSource(strings = {"info", ROLE, ROLE + " excluded", "rescan", "highlight"})
  void aPlaceWithNoTerminalIsReported(String command) {
    assertEquals(0, line.runAt(PlacedTerminal.NO_TERMINAL, placed.operator(), command));
    line.assertReplies(CommandMessages.noTerminalAt(PlacedTerminal.NO_TERMINAL));
  }

  @Test
  void theOwnerGivesAContainerARole() {
    assertEquals(1, line.run(placed.owner(), ROLE + " excluded"));

    assertEquals(ContainerRole.EXCLUDED, placed.settings().roleFor(PlacedTerminal.CONTAINER));
    line.assertReplies(
        CommandMessages.containerRoleSet(PlacedTerminal.CONTAINER, ContainerRole.EXCLUDED));
  }

  @Test
  void theConsoleGivesAContainerARole() {
    assertEquals(1, line.run(CONSOLE, ROLE + " excluded"));

    assertEquals(ContainerRole.EXCLUDED, placed.settings().roleFor(PlacedTerminal.CONTAINER));
  }

  @Test
  void theRoleAContainerAlreadyHoldsIsReportedAsUnchanged() {
    assertEquals(0, line.run(placed.owner(), ROLE + " general"));

    line.assertReplies(
        CommandMessages.containerRoleUnchanged(PlacedTerminal.CONTAINER, ContainerRole.GENERAL));
    placed.assertNothingWritten();
  }

  @Test
  void aContainerOutOfReachIsRefused() {
    assertEquals(0, line.run(CONSOLE, "role 40 64 3 excluded"));

    line.assertReplies(
        CommandMessages.containerNotReached(PlacedTerminal.TERMINAL, PlacedTerminal.OUT_OF_REACH));
    placed.assertNothingWritten();
  }

  @Test
  void aRoleThatIsNotOneIsRefused() {
    assertEquals(0, line.run(placed.owner(), ROLE + " locked"));

    line.assertReplies(CommandMessages.unknownRole("locked", "general, filtered, excluded"));
    placed.assertNothingWritten();
  }

  @Test
  void anyoneCanReadWhatRoleAContainerHolds() {
    assertEquals(1, line.run(placed.stranger(), ROLE));

    line.assertReplies(
        CommandMessages.containerRole(PlacedTerminal.CONTAINER, ContainerRole.GENERAL));
  }

  static Stream<Arguments> readers() {
    return Stream.of(
        reader("the owner", PlacedTerminal::owner),
        reader("a trusted guest", PlacedTerminal::guest),
        reader("the console", placed -> CONSOLE));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("readers")
  void whoeverMayOpenATerminalIsToldWhatItHolds(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking) {
    assertEquals(2, line.run(asking.apply(placed), "info"));

    line.assertReplies(
        CommandMessages.terminalInfoHeader(PlacedTerminal.TERMINAL),
        CommandMessages.terminalInfoRadius(new TerminalRadius(8, 8)),
        CommandMessages.terminalInfoAccess(TerminalAccessMode.TRUSTED),
        CommandMessages.terminalInfoPower(true),
        CommandMessages.terminalInfoContainers(new RoleTally(2, 0, 0)));
  }

  @Test
  void aStrangerIsNotToldWhatATerminalHolds() {
    assertEquals(0, line.run(placed.stranger(), "info"));

    line.assertReplies(
        CommandMessages.terminalInfoHeader(PlacedTerminal.TERMINAL),
        CommandMessages.terminalInfoRadius(new TerminalRadius(8, 8)),
        CommandMessages.terminalInfoAccess(TerminalAccessMode.TRUSTED),
        CommandMessages.terminalInfoWithheld());
  }

  @Test
  void theOwnerRescansOnceUntilTheCooldownEnds() {
    assertEquals(1, line.run(placed.owner(), "rescan"));
    line.assertReplies(CommandMessages.terminalRescanned(PlacedTerminal.TERMINAL, 2));
    placed.assertScans(1);

    assertEquals(0, line.run(placed.owner(), "rescan"));
    line.assertReplies(OperationMessages.rateLimited(ExpensiveOperation.RESCAN, 10));
    placed.assertScans(1);
  }

  @Test
  void theConsoleRescansAnyTerminal() {
    assertEquals(1, line.run(CONSOLE, "rescan"));

    placed.assertScans(1);
  }

  @Test
  void aRescanWithNoPowerIsReportedWithoutStartingTheCooldown() {
    placed.stopNetwork();

    assertEquals(0, line.run(placed.owner(), "rescan"));
    line.assertReplies(CommandMessages.terminalUnpowered(PlacedTerminal.TERMINAL));
    placed.assertScans(0);

    placed.startNetwork();

    assertEquals(1, line.run(placed.owner(), "rescan"));
  }

  @Test
  void whoeverMayOpenATerminalCanOutlineItsContainers() {
    assertEquals(2, line.run(placed.guest(), "highlight"));

    line.assertReplies(CommandMessages.terminalHighlighted(PlacedTerminal.TERMINAL, 2));
    placed
        .packets()
        .verify(
            () ->
                ServerPlayNetworking.send(
                    placed.guest(),
                    ContainerHighlightPayload.ofNetwork(
                        ContainerHighlightService.TICKS,
                        List.of(
                            new HighlightedContainer(
                                PlacedTerminal.CONTAINER, ContainerRole.GENERAL),
                            new HighlightedContainer(
                                PlacedTerminal.OTHER_CONTAINER, ContainerRole.GENERAL)))));
  }

  @Test
  void aStrangerCannotOutlineTheContainers() {
    assertEquals(0, line.run(placed.stranger(), "highlight"));

    line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    placed.packets().verifyNoInteractions();
  }

  @Test
  void theConsoleHasNoViewToOutlineAnythingIn() {
    assertEquals(0, line.run(CONSOLE, "highlight"));

    line.assertReplies(CommandMessages.highlightNeedsAPlayer());
  }

  private static Arguments reader(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking) {
    return Arguments.of(label, asking);
  }
}
