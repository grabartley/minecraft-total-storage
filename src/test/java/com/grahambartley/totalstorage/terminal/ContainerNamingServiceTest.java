package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class ContainerNamingServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final ContainerNamingService names = new ContainerNamingService();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aNameIsTrimmedAndKeptUntilAnEmptyOneTakesItOff() {
    assertEquals("", name());

    assertEquals(RoleChangeOutcome.CHANGED, rename(placed.owner(), "  Ore chest  "));
    assertEquals("Ore chest", name());

    assertEquals(RoleChangeOutcome.CHANGED, rename(placed.owner(), ""));
    assertEquals("", name());
  }

  @Test
  void aStrangerCannotNameAContainer() {
    assertEquals(RoleChangeOutcome.DENIED, rename(placed.stranger(), "Mine now"));
    placed.assertNothingWritten();
  }

  private String name() {
    return names.nameOf(placed.world(), PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER);
  }

  private RoleChangeOutcome rename(ServerPlayerEntity player, String name) {
    return names.rename(
        placed.world(),
        PlacedTerminal.TERMINAL,
        TerminalCaller.of(player),
        PlacedTerminal.CONTAINER,
        name);
  }
}
