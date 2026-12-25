package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerFilterServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final ContainerFilterService filters = new ContainerFilterService();

  @BeforeEach
  void filterTheContainer() {
    placed.configure(
        settings ->
            settings
                .withTag("ores")
                .withTag("spare parts")
                .withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.FILTERED));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aFilteredContainerStartsAcceptingNothing() {
    assertEquals(ContainerFilter.NONE, filter());
  }

  @Test
  void aTagIsAcceptedUntilItIsTakenBackOff() {
    assertEquals(RoleChangeOutcome.CHANGED, accept(" Ores ", true));
    assertEquals(ContainerFilter.ofTags("ores"), filter());

    assertEquals(RoleChangeOutcome.CHANGED, accept("ores", false));
    assertEquals(ContainerFilter.NONE, filter());
  }

  @ParameterizedTest(name = "accepting ''{0}''")
  @ValueSource(strings = {"ores", "", "   ", "gems"})
  void aTagAlreadyAcceptedOrBlankOrUnknownWritesNothing(String tag) {
    accepting("ores");

    assertEquals(RoleChangeOutcome.UNCHANGED, accept(tag, true));
    placed.assertNothingWritten();
  }

  @Test
  void clearingLeavesTheContainerFilteredAndAcceptingNothing() {
    accepting("ores", "spare parts");

    assertEquals(
        RoleChangeOutcome.CHANGED,
        filters.clear(
            placed.world(),
            PlacedTerminal.TERMINAL,
            TerminalCaller.of(placed.owner()),
            PlacedTerminal.CONTAINER));
    assertEquals(ContainerFilter.NONE, filter());
    assertEquals(ContainerRole.FILTERED, placed.settings().roleFor(PlacedTerminal.CONTAINER));
  }

  @Test
  void anEditForgetsTagsTheNetworkHasSinceLost() {
    accepting("ores", "spare parts");
    placed.configure(settings -> settings.withoutTag("spare parts"));

    accept("ores", false);

    assertEquals(ContainerFilter.NONE, filter());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"ores", "gems"})
  void aStrangerIsRefusedWhetherOrNotTheTagExists(String tag) {
    assertEquals(
        RoleChangeOutcome.DENIED,
        filters.accept(
            placed.world(),
            PlacedTerminal.TERMINAL,
            TerminalCaller.of(placed.stranger()),
            PlacedTerminal.CONTAINER,
            tag,
            true));
    placed.assertNothingWritten();
  }

  @Test
  void aStrangerCannotClearWhatAContainerAccepts() {
    accepting("ores");

    assertEquals(
        RoleChangeOutcome.DENIED,
        filters.clear(
            placed.world(),
            PlacedTerminal.TERMINAL,
            TerminalCaller.of(placed.stranger()),
            PlacedTerminal.CONTAINER));
    placed.assertNothingWritten();
  }

  @Test
  void aContainerOutOfReachIsRefusedBeforeTheTagIsLookedAt() {
    assertEquals(
        RoleChangeOutcome.NOT_IN_NETWORK, accept(PlacedTerminal.OUT_OF_REACH, "gems", true));
  }

  private void accepting(String... tags) {
    placed.configure(
        settings ->
            settings.withContainerFilter(PlacedTerminal.CONTAINER, ContainerFilter.ofTags(tags)));
  }

  private ContainerFilter filter() {
    return filters.filterOf(placed.world(), PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER);
  }

  private RoleChangeOutcome accept(String tag, boolean accepted) {
    return accept(PlacedTerminal.CONTAINER, tag, accepted);
  }

  private RoleChangeOutcome accept(BlockPos container, String tag, boolean accepted) {
    return filters.accept(
        placed.world(),
        PlacedTerminal.TERMINAL,
        TerminalCaller.of(placed.owner()),
        container,
        tag,
        accepted);
  }
}
