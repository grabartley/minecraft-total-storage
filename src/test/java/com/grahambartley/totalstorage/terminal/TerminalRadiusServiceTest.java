package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalRadiusServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalPower power = mock(TerminalPower.class);
  private final TerminalRadiusService radius = new TerminalRadiusService(power);

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "asking for {0} stores {1}")
  @CsvSource({"3, 3", "16, 16", "40, 16"})
  void aRadiusIsStoredWithinTheServerMaximumAndTheRegionIsWalkedAgain(int asked, int stored) {
    final TerminalRadius applied =
        radius.apply(placed.world(), PlacedTerminal.TERMINAL, asked).orElseThrow();

    assertEquals(new TerminalRadius(asked, stored), applied);
    assertEquals(stored, placed.settings().radius());
    verify(power).rescanIfRegionChanged(placed.world(), PlacedTerminal.TERMINAL);
  }

  @Test
  void loweringTheServerMaximumHoldsATerminalDownWithoutForgettingItsRadius() {
    placed.configure(settings -> settings.withRadius(12));
    placed.serverMaximum(4);

    assertEquals(
        Optional.of(new TerminalRadius(12, 4)),
        radius.current(placed.world(), PlacedTerminal.TERMINAL));
    assertEquals(12, placed.settings().radius());
  }

  @Test
  void aPlaceWithNoTerminalHasNoRadiusToReadOrSet() {
    assertEquals(Optional.empty(), radius.current(placed.world(), PlacedTerminal.NO_TERMINAL));
    assertEquals(Optional.empty(), radius.apply(placed.world(), PlacedTerminal.NO_TERMINAL, 4));
    verify(power, never()).rescanIfRegionChanged(any(), any());
  }
}
