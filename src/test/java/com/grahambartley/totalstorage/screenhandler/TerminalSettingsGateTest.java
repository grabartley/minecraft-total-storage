package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.Optional;
import net.minecraft.screen.ScreenHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalSettingsGateTest {
  private static final int SYNC_ID = 5;

  private static ScreenHandler hostHandler() {
    ScreenHandler open =
        mock(ScreenHandler.class, withSettings().extraInterfaces(TerminalSettingsHost.class));
    when(((TerminalSettingsHost) open).syncId()).thenReturn(SYNC_ID);
    return open;
  }

  @Test
  void anyOpenHandlerBoundToATerminalResolvesToItsHost() {
    final ScreenHandler open = hostHandler();

    assertSame(open, TerminalSettingsGate.hostOf(open, SYNC_ID).orElseThrow());
  }

  @ParameterizedTest
  @ValueSource(ints = {0, SYNC_ID - 1, SYNC_ID + 1})
  void aRequestNamingAnotherScreenResolvesToNothing(int syncId) {
    assertEquals(Optional.empty(), TerminalSettingsGate.hostOf(hostHandler(), syncId));
  }

  @Test
  void aHandlerThatIsNotBoundToATerminalResolvesToNothing() {
    assertEquals(Optional.empty(), TerminalSettingsGate.hostOf(mock(ScreenHandler.class), SYNC_ID));
    assertEquals(Optional.empty(), TerminalSettingsGate.hostOf(null, SYNC_ID));
  }
}
