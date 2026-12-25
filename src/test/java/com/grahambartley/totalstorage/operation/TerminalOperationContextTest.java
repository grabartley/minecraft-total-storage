package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class TerminalOperationContextTest {
  private static final int OPEN_SCREEN = 7;

  @Test
  void aRequestNamingAnotherScreenReachesNoNetwork() {
    TerminalScreenHandler terminal = mock(TerminalScreenHandler.class);
    when(terminal.syncId()).thenReturn(OPEN_SCREEN);
    ServerPlayerEntity player = playerInAWorld();
    player.currentScreenHandler = terminal;

    assertReachesNoNetwork(player, OPEN_SCREEN + 1);
  }

  @Test
  void aPlayerWithNoTerminalOpenReachesNoNetwork() {
    ServerPlayerEntity player = playerInAWorld();
    player.currentScreenHandler = mock(PlayerScreenHandler.class);

    assertReachesNoNetwork(player, OPEN_SCREEN);
  }

  private static ServerPlayerEntity playerInAWorld() {
    ServerPlayerEntity player = mock(ServerPlayerEntity.class);
    when(player.getWorld()).thenReturn(mock(ServerWorld.class));
    return player;
  }

  private static void assertReachesNoNetwork(ServerPlayerEntity player, int syncId) {
    try (MockedStatic<TerminalNetworks> networks = mockStatic(TerminalNetworks.class)) {
      assertTrue(TerminalOperationContext.open(player, syncId).isEmpty());
      networks.verifyNoInteractions();
    }
  }
}
