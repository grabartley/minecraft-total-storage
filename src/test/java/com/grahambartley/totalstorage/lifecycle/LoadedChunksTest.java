package com.grahambartley.totalstorage.lifecycle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class LoadedChunksTest {
  private final ServerWorld world = mock(ServerWorld.class);

  @ParameterizedTest(name = "{0}, {1} held: {2}")
  @CsvSource({"-1, 16, true", "-16, 31, true", "0, 16, false", "-17, 16, false", "-1, 32, false"})
  void aPositionIsHeldWhileItsChunkIsLoaded(int x, int z, boolean held) {
    final ServerChunkManager chunks = mock(ServerChunkManager.class);
    when(world.getChunkManager()).thenReturn(chunks);
    when(chunks.isChunkLoaded(-1, 1)).thenReturn(true);

    assertEquals(held, LoadedChunks.holds(world, new BlockPos(x, 64, z)));
  }

  @Test
  void aMissingWorldOrPositionIsNotHeld() {
    assertFalse(LoadedChunks.holds(null, BlockPos.ORIGIN));
    assertFalse(LoadedChunks.holds(world, null));
  }
}
