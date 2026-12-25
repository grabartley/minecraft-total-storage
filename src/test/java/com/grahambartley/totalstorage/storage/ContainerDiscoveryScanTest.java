package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkManager;
import net.minecraft.world.chunk.WorldChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class ContainerDiscoveryScanTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final ScanRegion TWO_CHUNKS = new ScanRegion(new BlockPos(15, 64, 8), 4);

  private final World world = mock(World.class);
  private final ChunkManager chunks = mock(ChunkManager.class);
  private final NetworkEligibility eligibility = mock(NetworkEligibility.class);
  private final ContainerDiscoveryScan scan =
      new ContainerDiscoveryScan(
          new StorageProviderResolver((world, pos) -> new FakeSlottedStorage(27)), eligibility);

  @BeforeEach
  void setUp() {
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
    when(world.getChunkManager()).thenReturn(chunks);
    when(eligibility.allowsBlockAt(any(), any())).thenReturn(true);
  }

  @Test
  void containersAreListedByPositionWhateverOrderTheirChunksHoldThem() {
    loadChunk(0, new BlockPos(14, 66, 8), new BlockPos(14, 64, 9), new BlockPos(12, 67, 8));
    loadChunk(1, new BlockPos(17, 64, 8), new BlockPos(16, 65, 8));

    assertEquals(
        List.of(
            new BlockPos(12, 67, 8),
            new BlockPos(14, 64, 9),
            new BlockPos(14, 66, 8),
            new BlockPos(16, 65, 8),
            new BlockPos(17, 64, 8)),
        positions(scan.scan(world, TWO_CHUNKS)));
  }

  @Test
  void everyChunkInReachIsCountedAsVisitedOrSkipped() {
    loadChunk(0, new BlockPos(14, 64, 8));

    ContainerScanResult result = scan.scan(world, TWO_CHUNKS);

    assertEquals(1, result.chunksVisited());
    assertEquals(1, result.chunksSkipped());
    assertEquals(List.of(new BlockPos(14, 64, 8)), positions(result));
  }

  private void loadChunk(int chunkX, BlockPos... holding) {
    final WorldChunk chunk = mock(WorldChunk.class);
    when(chunk.getBlockEntityPositions()).thenReturn(new LinkedHashSet<>(List.of(holding)));
    when(chunks.getWorldChunk(chunkX, 0, false)).thenReturn(chunk);
  }

  private static List<BlockPos> positions(ContainerScanResult result) {
    return result.providers().stream().map(provider -> provider.origin().pos()).toList();
  }
}
