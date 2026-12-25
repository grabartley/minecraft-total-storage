package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerAssignmentWriterTest {
  private static final TerminalCaller CONSOLE = TerminalCaller.of(null, true);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final ContainerAssignmentWriter writer = new ContainerAssignmentWriter();

  @AfterEach
  void close() {
    placed.close();
  }

  static Stream<Arguments> allowed() {
    return Stream.of(
        Arguments.of("the owner", caller(placed -> TerminalCaller.of(placed.owner()))),
        Arguments.of("an operator", caller(placed -> TerminalCaller.of(placed.operator()))),
        Arguments.of("the console", caller(placed -> CONSOLE)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("allowed")
  void whoeverRunsTheTerminalMayConfigureItsContainers(
      String label, Function<PlacedTerminal, TerminalCaller> caller) {
    assertEquals(
        RoleChangeOutcome.CHANGED,
        exclude(caller.apply(placed), PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER));
    assertEquals(ContainerRole.EXCLUDED, placed.settings().roleFor(PlacedTerminal.CONTAINER));
  }

  static Stream<Arguments> refusals() {
    final Function<PlacedTerminal, TerminalCaller> owner =
        placed -> TerminalCaller.of(placed.owner());
    final Function<PlacedTerminal, TerminalCaller> stranger =
        placed -> TerminalCaller.of(placed.stranger());
    return Stream.of(
        Arguments.of(
            "a stranger",
            stranger,
            PlacedTerminal.TERMINAL,
            PlacedTerminal.CONTAINER,
            RoleChangeOutcome.DENIED),
        Arguments.of(
            "a trusted guest",
            caller(placed -> TerminalCaller.of(placed.guest())),
            PlacedTerminal.TERMINAL,
            PlacedTerminal.CONTAINER,
            RoleChangeOutcome.DENIED),
        Arguments.of(
            "nobody at all",
            caller(placed -> null),
            PlacedTerminal.TERMINAL,
            PlacedTerminal.CONTAINER,
            RoleChangeOutcome.DENIED),
        Arguments.of(
            "a stranger asking about a container out of reach",
            stranger,
            PlacedTerminal.TERMINAL,
            PlacedTerminal.OUT_OF_REACH,
            RoleChangeOutcome.DENIED),
        Arguments.of(
            "a container out of reach",
            owner,
            PlacedTerminal.TERMINAL,
            PlacedTerminal.OUT_OF_REACH,
            RoleChangeOutcome.NOT_IN_NETWORK),
        Arguments.of(
            "a place with no terminal",
            owner,
            PlacedTerminal.NO_TERMINAL,
            PlacedTerminal.CONTAINER,
            RoleChangeOutcome.NO_TERMINAL));
  }

  @ParameterizedTest(name = "{0} gives {4}")
  @MethodSource("refusals")
  void aRefusedChangeSaysWhyAndWritesNothing(
      String label,
      Function<PlacedTerminal, TerminalCaller> caller,
      BlockPos terminal,
      BlockPos container,
      RoleChangeOutcome expected) {
    assertEquals(expected, exclude(caller.apply(placed), terminal, container));
    placed.assertNothingWritten();
  }

  @Test
  void aTerminalWithNoPowerReachesNoContainer() {
    placed.stopNetwork();

    assertEquals(
        RoleChangeOutcome.NOT_IN_NETWORK,
        exclude(CONSOLE, PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER));
    placed.assertNothingWritten();
  }

  @Test
  void aChangeThatAltersNothingWritesNothing() {
    placed.configure(
        settings -> settings.withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.EXCLUDED));

    assertEquals(
        RoleChangeOutcome.UNCHANGED,
        exclude(CONSOLE, PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER));
    placed.assertNothingWritten();
  }

  @Test
  void aChangeReturningNothingPutsTheContainerBackToTheDefault() {
    placed.configure(
        settings -> settings.withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.EXCLUDED));

    final RoleChangeOutcome outcome =
        writer.write(
            placed.world(),
            PlacedTerminal.TERMINAL,
            CONSOLE,
            PlacedTerminal.CONTAINER,
            assignment -> null);

    assertEquals(RoleChangeOutcome.CHANGED, outcome);
    assertEquals(
        ContainerAssignment.DEFAULT, placed.settings().assignmentFor(PlacedTerminal.CONTAINER));
  }

  private RoleChangeOutcome exclude(TerminalCaller caller, BlockPos terminal, BlockPos container) {
    return writer.write(
        placed.world(),
        terminal,
        caller,
        container,
        assignment -> assignment.withRole(ContainerRole.EXCLUDED));
  }

  private static Function<PlacedTerminal, TerminalCaller> caller(
      Function<PlacedTerminal, TerminalCaller> caller) {
    return caller;
  }
}
