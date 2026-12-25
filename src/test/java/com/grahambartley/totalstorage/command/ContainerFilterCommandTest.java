package com.grahambartley.totalstorage.command;

import static com.grahambartley.totalstorage.command.TerminalCommandLine.CONSOLE;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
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
class ContainerFilterCommandTest {
  private static final String FILTER = "filter 4 64 3";

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalCommandLine line = new TerminalCommandLine(placed);

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "terminal filter {0}")
  @ValueSource(strings = {"add wood", "remove stone", "clear"})
  void nobodyButTheOwnerMayChangeAFilter(String edit) {
    accepting("stone");

    for (final ServerPlayerEntity asking : List.of(placed.stranger(), placed.guest())) {
      assertEquals(0, line.run(asking, FILTER + " " + edit));
      line.assertReplies(CommandMessages.terminalNotYours(PlacedTerminal.TERMINAL));
    }
    placed.assertNothingWritten();
  }

  @ParameterizedTest(name = "terminal filter {0}")
  @ValueSource(strings = {"", " add wood", " remove wood", " clear"})
  void aPlaceWithNoTerminalIsReported(String edit) {
    assertEquals(0, line.runAt(PlacedTerminal.NO_TERMINAL, CONSOLE, FILTER + edit));
    line.assertReplies(CommandMessages.noTerminalAt(PlacedTerminal.NO_TERMINAL));
  }

  @ParameterizedTest(name = "terminal filter {0}")
  @ValueSource(strings = {"", " add wood", " remove wood", " clear"})
  void aContainerThatIsNotFilteredHasNoFilterToReadOrChange(String edit) {
    assertEquals(0, line.run(placed.owner(), FILTER + edit));

    line.assertReplies(ContainerMessages.containerNotFiltered(PlacedTerminal.CONTAINER));
    placed.assertNothingWritten();
  }

  @Test
  void theOwnerAcceptsATagAndTakesItBackOff() {
    accepting();

    assertEquals(1, line.run(placed.owner(), FILTER + " add wood"));
    line.assertReplies(ContainerMessages.containerFilterAdded(PlacedTerminal.CONTAINER, "wood"));
    assertEquals(Set.of("wood"), accepted());

    assertEquals(1, line.run(placed.owner(), FILTER + " remove wood"));
    line.assertReplies(ContainerMessages.containerFilterRemoved(PlacedTerminal.CONTAINER, "wood"));
    assertEquals(Set.of(), accepted());
  }

  @Test
  void theConsoleChangesAnyFilter() {
    accepting();

    assertEquals(1, line.run(CONSOLE, FILTER + " add wood"));
    assertEquals(Set.of("wood"), accepted());

    assertEquals(1, line.run(CONSOLE, FILTER + " clear"));
    line.assertReplies(ContainerMessages.containerFilterCleared(PlacedTerminal.CONTAINER));
    assertEquals(Set.of(), accepted());
  }

  @Test
  void aTagAlreadyAcceptedIsReportedAsUnchanged() {
    accepting("wood");

    assertEquals(0, line.run(placed.owner(), FILTER + " add wood"));

    line.assertReplies(
        ContainerMessages.containerFilterUnchanged(PlacedTerminal.CONTAINER, "wood"));
    placed.assertNothingWritten();
  }

  @Test
  void aTagTheNetworkDoesNotKnowIsRefused() {
    accepting();

    assertEquals(0, line.run(placed.owner(), FILTER + " add nonsense"));

    line.assertReplies(ContainerMessages.unknownTag("nonsense"));
    placed.assertNothingWritten();
  }

  @Test
  void anyoneCanReadWhatAContainerAccepts() {
    accepting();
    assertEquals(0, line.run(placed.stranger(), FILTER));
    line.assertReplies(ContainerMessages.containerFilterEmpty(PlacedTerminal.CONTAINER));

    accepting("wood");
    assertEquals(1, line.run(placed.stranger(), FILTER));
    line.assertReplies(
        ContainerMessages.containerFilter(PlacedTerminal.CONTAINER, List.of("wood")));
  }

  private void accepting(String... tags) {
    placed.configure(
        settings ->
            settings
                .withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.FILTERED)
                .withContainerFilter(
                    PlacedTerminal.CONTAINER, ContainerFilter.of(List.of(tags), List.of())));
  }

  private Set<String> accepted() {
    return Set.copyOf(placed.settings().filterFor(PlacedTerminal.CONTAINER).tagIds());
  }
}
