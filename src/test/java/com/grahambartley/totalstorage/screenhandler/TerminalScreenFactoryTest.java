package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalScreenFactoryTest {
  private final PlacedTerminal placed = new PlacedTerminal();

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void onlyWhoeverMayAdministerIsToldTheyMay() {
    assertEquals(TerminalPermission.ADMINISTER, openedBy(placed.owner()).permission());
    assertEquals(TerminalPermission.ADMINISTER, openedBy(placed.operator()).permission());
    assertEquals(TerminalPermission.USE, openedBy(placed.guest()).permission());
  }

  @ParameterizedTest
  @CsvSource({"32, 8", "8, 8", "3, 3"})
  void theScreenIsToldTheReachTheTerminalReallyHas(int serverMaximum, int expected) {
    placed.serverMaximum(serverMaximum);

    assertEquals(expected, openedBy(placed.owner()).radius());
  }

  @Test
  void theScreenOpensKnowingTheTerminalAndItsTags() {
    NetworkTagSet tags = NetworkTagSet.defaults().withCustomTag("castle");
    placed.configure(settings -> settings.withTags(tags));

    TerminalOpenData opened = openedBy(placed.owner());

    assertEquals(PlacedTerminal.TERMINAL, opened.terminal());
    assertEquals(tags, opened.tags());
  }

  private TerminalOpenData openedBy(ServerPlayerEntity player) {
    return new TerminalScreenFactory(placed.world(), PlacedTerminal.TERMINAL)
        .getScreenOpeningData(player);
  }
}
