package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TerminalSettingsContextTest {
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
}
