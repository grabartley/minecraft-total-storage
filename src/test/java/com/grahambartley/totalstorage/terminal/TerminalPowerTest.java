package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.claim.ContainerOwnership;
import net.minecraft.block.BlockState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class TerminalPowerTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalPower power = TerminalNetworks.power();

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "a radius of {0} under a maximum of {1} costs {2} scans")
  @CsvSource({"8, 16, 0", "8, 8, 0", "5, 16, 1", "8, 4, 1"})
  void aRunningTerminalIsScannedAgainOnlyWhenItsReachChanged(
      int radius, int serverMaximum, int scans) {
    when(placed.server().getWorld(PlacedTerminal.OVERWORLD)).thenReturn(placed.world());
    placed.configure(settings -> settings.withRadius(radius));
    placed.serverMaximum(serverMaximum);

    power.rescanAllIfRegionChanged(placed.server());

    placed.assertScans(scans);
  }

  @Test
  void aTerminalThatLosesItsSignalStopsAndGivesUpItsContainers() {
    final BlockState powered = placed.world().getBlockState(PlacedTerminal.TERMINAL);
    when(powered.with(any(), anyBoolean())).thenReturn(powered);

    try (MockedStatic<ContainerOwnership> claims = mockStatic(ContainerOwnership.class)) {
      power.signalChanged(placed.world(), PlacedTerminal.TERMINAL, powered);

      claims.verify(() -> ContainerOwnership.release(placed.world(), PlacedTerminal.TERMINAL));
    }
    verify(placed.network()).powerOff();
    assertFalse(power.isActive(placed.world(), PlacedTerminal.TERMINAL));
  }
}
