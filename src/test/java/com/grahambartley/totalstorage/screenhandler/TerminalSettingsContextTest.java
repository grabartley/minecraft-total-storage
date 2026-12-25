package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalSettingsContextTest {
  private static final int SYNC_ID = 5;
  private static final BlockPos CHEST = new BlockPos(1, 64, 2);
  private static final BlockPos BARREL = new BlockPos(5, 64, 2);

  static Stream<Arguments> edits() {
    return Stream.of(
        Arguments.of("a terminal editing the terminal", Optional.empty(), Optional.empty(), true),
        Arguments.of("a terminal editing a container", Optional.empty(), Optional.of(CHEST), true),
        Arguments.of("a card editing its container", Optional.of(CHEST), Optional.of(CHEST), true),
        Arguments.of("a card editing another", Optional.of(CHEST), Optional.of(BARREL), false),
        Arguments.of("a card editing the terminal", Optional.of(CHEST), Optional.empty(), false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("edits")
  void aHostFocusedOnOneContainerMayOnlyEditThatContainer(
      String label, Optional<BlockPos> focus, Optional<BlockPos> edited, boolean covered) {
    assertEquals(covered, TerminalSettingsContext.covers(focus, edited));
  }

  private static ScreenHandler hostHandler() {
    ScreenHandler open =
        mock(ScreenHandler.class, withSettings().extraInterfaces(TerminalSettingsHost.class));
    when(((TerminalSettingsHost) open).syncId()).thenReturn(SYNC_ID);
    return open;
  }

  @Test
  void anyOpenHandlerBoundToATerminalResolvesToItsHost() {
    final ScreenHandler open = hostHandler();

    assertSame(open, TerminalSettingsContext.hostOf(open, SYNC_ID).orElseThrow());
  }

  @ParameterizedTest
  @ValueSource(ints = {0, SYNC_ID - 1, SYNC_ID + 1})
  void aRequestNamingAnotherScreenResolvesToNothing(int syncId) {
    assertEquals(Optional.empty(), TerminalSettingsContext.hostOf(hostHandler(), syncId));
  }

  @Test
  void aHandlerThatIsNotBoundToATerminalResolvesToNothing() {
    assertEquals(
        Optional.empty(), TerminalSettingsContext.hostOf(mock(ScreenHandler.class), SYNC_ID));
    assertEquals(Optional.empty(), TerminalSettingsContext.hostOf(null, SYNC_ID));
  }
}
