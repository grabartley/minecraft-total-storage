package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.TerminalMessages;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class TerminalOpenerTest {
  private final PlacedTerminal placed = new PlacedTerminal();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aPlayerTheTerminalLetsInIsShownItAndRecordedAsAViewer() {
    final ServerPlayerEntity guest = placed.guest();
    when(guest.openHandledScreen(any())).thenReturn(OptionalInt.of(PlacedTerminal.SYNC_ID));

    assertEquals(TerminalOpenState.READY, open(PlacedTerminal.TERMINAL, guest));

    assertEquals(Set.of(guest.getUuid()), viewers());
  }

  @Test
  void aStrangerIsToldTheyMayNotOpenItAndIsShownNothing() {
    final ServerPlayerEntity stranger = placed.stranger();

    assertEquals(TerminalOpenState.DENIED, open(PlacedTerminal.TERMINAL, stranger));

    verify(stranger).sendMessage(TerminalMessages.accessDenied(), true);
    assertShownNothing(stranger);
  }

  @Test
  void anUnpoweredTerminalSaysSoAndShowsNothingEvenToItsOwner() {
    placed.powered(false);

    assertEquals(TerminalOpenState.UNPOWERED, open(PlacedTerminal.TERMINAL, placed.owner()));

    verify(placed.owner()).sendMessage(TerminalMessages.unpowered(), true);
    assertShownNothing(placed.owner());
  }

  @Test
  void aPositionHoldingNoTerminalShowsNothingAndSaysNothing() {
    assertEquals(TerminalOpenState.MISSING, open(PlacedTerminal.NO_TERMINAL, placed.owner()));

    verify(placed.owner(), never()).sendMessage(any(), anyBoolean());
    assertShownNothing(placed.owner());
  }

  @Test
  void aPlayerWhoseScreenDidNotOpenIsNotRecordedAsAViewer() {
    when(placed.owner().openHandledScreen(any())).thenReturn(OptionalInt.empty());

    assertEquals(TerminalOpenState.REFUSED, open(PlacedTerminal.TERMINAL, placed.owner()));

    assertEquals(Set.of(), viewers());
  }

  private TerminalOpenState open(BlockPos pos, ServerPlayerEntity player) {
    return TerminalOpener.open(placed.world(), pos, player);
  }

  private static void assertShownNothing(ServerPlayerEntity player) {
    verify(player, never()).openHandledScreen(any());
    assertEquals(Set.of(), viewers());
  }

  private static Set<UUID> viewers() {
    return Set.copyOf(TerminalAccessControl.viewers().viewing(PlacedTerminal.ADDRESS));
  }
}
