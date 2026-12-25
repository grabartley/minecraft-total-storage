package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.stream.Stream;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerRoleEvictionTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final ServerChunkManager chunks = mock(ServerChunkManager.class);

  @BeforeEach
  void configureTwoContainers() {
    when(placed.world().getChunkManager()).thenReturn(chunks);
    when(chunks.isChunkLoaded(0, 0)).thenReturn(true);
    placed.configure(
        settings ->
            settings
                .withTag("ores")
                .withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.FILTERED)
                .withContainerFilter(PlacedTerminal.CONTAINER, ContainerFilter.ofTags("ores"))
                .withContainerRole(PlacedTerminal.OTHER_CONTAINER, ContainerRole.EXCLUDED));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aBrokenContainerIsForgottenAndTheOthersAreKept() {
    assertTrue(remove(PlacedTerminal.TERMINAL, broken(PlacedTerminal.CONTAINER)));

    assertEquals(
        ContainerAssignment.DEFAULT, placed.settings().assignmentFor(PlacedTerminal.CONTAINER));
    assertEquals(ContainerRole.EXCLUDED, placed.settings().roleFor(PlacedTerminal.OTHER_CONTAINER));
  }

  static Stream<Arguments> nothingToForget() {
    return Stream.of(
        Arguments.of(
            "a container nobody configured",
            PlacedTerminal.TERMINAL,
            broken(PlacedTerminal.OUT_OF_REACH)),
        Arguments.of(
            "the same position in another world",
            PlacedTerminal.TERMINAL,
            new StorageOrigin(World.NETHER, PlacedTerminal.CONTAINER)),
        Arguments.of(
            "a place whose terminal is gone",
            PlacedTerminal.NO_TERMINAL,
            broken(PlacedTerminal.CONTAINER)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("nothingToForget")
  void aRemovalThatConcernsNothingConfiguredWritesNothing(
      String label, BlockPos terminal, StorageOrigin removed) {
    assertFalse(remove(terminal, removed));
    placed.assertNothingWritten();
  }

  @Test
  void aRemovalNeverLoadsTheChunkTheTerminalIsIn() {
    when(chunks.isChunkLoaded(0, 0)).thenReturn(false);

    assertFalse(remove(PlacedTerminal.TERMINAL, broken(PlacedTerminal.CONTAINER)));

    verify(placed.world(), never()).getBlockEntity(any());
  }

  private boolean remove(BlockPos terminal, StorageOrigin removed) {
    return new ContainerRoleEviction(placed.world(), terminal).containerRemoved(removed);
  }

  private static StorageOrigin broken(BlockPos container) {
    return new StorageOrigin(PlacedTerminal.OVERWORLD, container);
  }
}
