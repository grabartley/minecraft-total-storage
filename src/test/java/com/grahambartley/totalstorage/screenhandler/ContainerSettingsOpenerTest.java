package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.claim.ContainerOwnership;
import com.grahambartley.totalstorage.network.ContainerSettingsOfferPayload;
import com.grahambartley.totalstorage.network.ContainerSettingsRequestPayload;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.TerminalMessages;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.HopperScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class ContainerSettingsOpenerTest {
  private static final ContainerSettingsRequestPayload REQUEST =
      new ContainerSettingsRequestPayload(PlacedTerminal.SYNC_ID);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final MockedStatic<ContainerOwnership> claims = mockStatic(ContainerOwnership.class);

  @BeforeEach
  void claimTheContainer() {
    claims
        .when(() -> ContainerOwnership.ownerOf(any(), any()))
        .thenReturn(Optional.of(PlacedTerminal.TERMINAL));
    placed
        .packets()
        .when(
            () ->
                ServerPlayNetworking.canSend(
                    any(ServerPlayerEntity.class), eq(ContainerSettingsOfferPayload.ID)))
        .thenReturn(true);
  }

  @AfterEach
  void close() {
    claims.close();
    placed.close();
  }

  static Stream<Arguments> administrators() {
    return Stream.of(
        player("the owner", PlacedTerminal::owner),
        player("an operator", PlacedTerminal::operator));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("administrators")
  void whoeverRunsTheTerminalOpensTheCardOfTheContainerTheyAreIn(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking) {
    final ServerPlayerEntity player = inTheContainer(asking.apply(placed));
    when(player.openHandledScreen(any())).thenReturn(OptionalInt.of(1));

    assertTrue(ContainerSettingsOpener.offer(player));
    assertEquals(ContainerSettingsOffer.OFFERED, ContainerSettingsOpener.open(player, REQUEST));

    placed
        .packets()
        .verify(
            () ->
                ServerPlayNetworking.send(
                    player, new ContainerSettingsOfferPayload(PlacedTerminal.SYNC_ID)));
    verify(player)
        .openHandledScreen(
            new ContainerSettingsScreenFactory(
                new ContainerSettingsOpenData(PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER)));
    assertTrue(TerminalAccessControl.viewers().isViewing(PlacedTerminal.ADDRESS, player.getUuid()));
  }

  static Stream<Arguments> everybodyElse() {
    return Stream.of(
        player("a trusted guest", PlacedTerminal::guest),
        player("a stranger", PlacedTerminal::stranger));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("everybodyElse")
  void aPlayerWhoCannotAdministerTheTerminalIsRefusedItsCards(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking) {
    final ServerPlayerEntity player = inTheContainer(asking.apply(placed));

    assertFalse(ContainerSettingsOpener.offer(player));
    assertEquals(ContainerSettingsOffer.DENIED, ContainerSettingsOpener.open(player, REQUEST));

    verify(player).sendMessage(TerminalMessages.notYours(), true);
    assertNothingOpened(player);
  }

  @Test
  void aContainerWhoseNetworkIsNotRunningOffersNothing() {
    placed.stopNetwork();
    final ServerPlayerEntity player = inTheContainer(placed.owner());

    assertFalse(ContainerSettingsOpener.offer(player));
    assertEquals(ContainerSettingsOffer.NO_NETWORK, ContainerSettingsOpener.open(player, REQUEST));

    verify(player).sendMessage(TerminalMessages.containerInNoNetwork(), true);
    assertNothingOpened(player);
  }

  @Test
  void aRequestNamingAnotherScreenOpensNothing() {
    final ServerPlayerEntity player = inTheContainer(placed.owner());

    ContainerSettingsOpener.open(
        player, new ContainerSettingsRequestPayload(PlacedTerminal.SYNC_ID + 1));

    assertNothingOpened(player);
  }

  private static ServerPlayerEntity inTheContainer(ServerPlayerEntity player) {
    player.currentScreenHandler =
        new HopperScreenHandler(
            PlacedTerminal.SYNC_ID,
            new PlayerInventory(player),
            new HopperBlockEntity(PlacedTerminal.CONTAINER, Blocks.HOPPER.getDefaultState()));
    return player;
  }

  private void assertNothingOpened(ServerPlayerEntity player) {
    verify(player, never()).openHandledScreen(any());
    placed.packets().verify(() -> ServerPlayNetworking.send(any(), any()), never());
  }

  private static Arguments player(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking) {
    return Arguments.of(label, asking);
  }
}
