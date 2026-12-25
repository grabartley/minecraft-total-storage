package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.network.ContainerHighlightPayload;
import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerHighlightServiceTest {
  private static final int TEN_SECONDS = 200;

  private final PlacedTerminal placed = new PlacedTerminal();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aHighlightIsSentToThePlayerWhoAskedNamingEachContainerWithItsRole() {
    placed.configure(
        settings ->
            settings.withContainerRole(PlacedTerminal.OTHER_CONTAINER, ContainerRole.EXCLUDED));

    assertEquals(
        2,
        ContainerHighlightService.highlight(
            placed.owner(), placed.world(), PlacedTerminal.TERMINAL));

    placed
        .packets()
        .verify(
            () ->
                ServerPlayNetworking.send(
                    placed.owner(),
                    ContainerHighlightPayload.ofNetwork(
                        ContainerHighlightService.TICKS,
                        List.of(
                            new HighlightedContainer(
                                PlacedTerminal.CONTAINER, ContainerRole.GENERAL),
                            new HighlightedContainer(
                                PlacedTerminal.OTHER_CONTAINER, ContainerRole.EXCLUDED)))));
  }

  @Test
  void aTerminalRunningNoNetworkNamesNothingAndOutlinesNobody() {
    placed.stopNetwork();
    when(placed.world().getPlayers(any())).thenReturn(List.of(placed.owner()));

    assertEquals(
        List.of(), ContainerHighlightService.containersOf(placed.world(), PlacedTerminal.TERMINAL));
    assertEquals(
        List.of(),
        ContainerHighlightService.highlightForEveryoneNearby(
            placed.world(), PlacedTerminal.TERMINAL));
  }

  @Test
  void aPositionHoldingNoTerminalNamesNothingRatherThanThrowing() {
    assertEquals(
        List.of(),
        ContainerHighlightService.containersOf(placed.world(), PlacedTerminal.NO_TERMINAL));
  }

  @ParameterizedTest
  @EnumSource(ContainerRole.class)
  void aLocatedContainerIsOutlinedAloneForTenSeconds(ContainerRole role) {
    final HighlightedContainer container = new HighlightedContainer(new BlockPos(1, 2, 3), role);

    final ContainerHighlightPayload payload = ContainerHighlightService.locatedPayload(container);

    assertEquals(TEN_SECONDS, payload.ticks());
    assertEquals(List.of(container), payload.containers());
    assertTrue(payload.located());
  }
}
