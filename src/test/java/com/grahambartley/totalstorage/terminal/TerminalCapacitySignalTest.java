package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.block.TerminalBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalCapacitySignalTest {
  private static final BlockPos HERE = new BlockPos(1, 2, 3);

  private final ServerWorld world = mock(ServerWorld.class);

  @ParameterizedTest(name = "powered {0}, {1} of 100 slots used, threshold {2} warns {3}")
  @CsvSource({
    "true, 90, 90, true",
    "true, 89, 90, false",
    "true, 0, 90, false",
    "true, 100, 100, true",
    "true, 100, 0, false",
    "false, 100, 90, false"
  })
  void onlyAPoweredTerminalAtItsThresholdWarns(
      boolean powered, int used, int threshold, boolean expected) {
    assertEquals(
        expected,
        TerminalCapacitySignal.warns(
            terminal(powered, false), new NetworkCapacity(used, 100), threshold));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void theBlockIsWrittenWhenItsWarningChanges(boolean warning) {
    BlockState before = terminal(true, !warning);
    BlockState after = terminal(true, warning);
    when(before.with(TerminalBlock.NEAR_CAPACITY, warning)).thenReturn(after);
    when(world.getBlockState(HERE)).thenReturn(before);

    assertTrue(TerminalCapacitySignal.show(world, HERE, warning));

    verify(world).setBlockState(HERE, after, Block.NOTIFY_ALL);
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void writingTheStateItAlreadyHoldsIsSkipped(boolean warning) {
    BlockState held = terminal(true, warning);
    when(world.getBlockState(HERE)).thenReturn(held);

    assertFalse(TerminalCapacitySignal.show(world, HERE, warning));

    verify(world, never()).setBlockState(any(), any(), anyInt());
  }

  @Test
  void aBlockThatIsNotATerminalIsLeftAlone() {
    when(world.getBlockState(HERE)).thenReturn(Blocks.STONE.getDefaultState());

    assertFalse(TerminalCapacitySignal.show(world, HERE, true));

    verify(world, never()).setBlockState(any(), any(), anyInt());
  }

  private static BlockState terminal(boolean powered, boolean warning) {
    final BlockState state = mock(BlockState.class);
    when(state.contains(TerminalBlock.POWERED)).thenReturn(true);
    when(state.get(TerminalBlock.POWERED)).thenReturn(powered);
    when(state.contains(TerminalBlock.NEAR_CAPACITY)).thenReturn(true);
    when(state.get(TerminalBlock.NEAR_CAPACITY)).thenReturn(warning);
    return state;
  }
}
