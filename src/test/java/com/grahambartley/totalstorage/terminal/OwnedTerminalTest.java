package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OwnedTerminalTest {
  @Test
  void aNegativeCountIsNeverReportedBack() {
    assertEquals(0, new OwnedTerminal(BlockPos.ORIGIN, -4).customTags());
  }

  @Test
  void aMutablePositionIsPinnedSoItCannotMoveUnderTheList() {
    final BlockPos.Mutable moving = new BlockPos.Mutable(1, 2, 3);
    final OwnedTerminal terminal = new OwnedTerminal(moving, 1);

    moving.set(9, 9, 9);

    assertEquals(new BlockPos(1, 2, 3), terminal.pos());
  }

  @ParameterizedTest(name = "{0} custom tags: {1}")
  @CsvSource({"0, false", "1, true", "3, true"})
  void aTerminalIsWorthCopyingFromOnceItHoldsACustomTag(int customTags, boolean worthCopying) {
    assertEquals(
        worthCopying, new OwnedTerminal(BlockPos.ORIGIN, customTags).holdsAnythingToCopy());
  }
}
