package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class StorageOriginTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final RegistryKey<World> NETHER =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "the_nether"));

  @Test
  void mutablePositionIsCopiedSoLaterMovementDoesNotChangeIdentity() {
    BlockPos.Mutable cursor = new BlockPos.Mutable(4, 64, -9);
    StorageOrigin origin = new StorageOrigin(OVERWORLD, cursor);

    cursor.set(100, 100, 100);

    assertEquals(new StorageOrigin(OVERWORLD, new BlockPos(4, 64, -9)), origin);
  }

  @Test
  void describeNamesTheWorldAndCoordinates() {
    StorageOrigin origin = new StorageOrigin(OVERWORLD, new BlockPos(4, 64, -9));

    assertEquals("minecraft:overworld [4, 64, -9]", origin.describe());
  }

  @Test
  void ofTakesTheRegistryKeyFromTheWorld() {
    World world = mock(World.class);
    when(world.getRegistryKey()).thenReturn(NETHER);

    assertEquals(
        new StorageOrigin(NETHER, new BlockPos(1, 2, 3)),
        StorageOrigin.of(world, new BlockPos(1, 2, 3)));
  }

  @ParameterizedTest
  @CsvSource({
    "0, 0, 0, 0",
    "15, 15, 0, 0",
    "16, 0, 1, 0",
    "-1, -1, -1, -1",
    "-16, -16, -1, -1",
    "-17, 0, -2, 0",
  })
  void aContainerKnowsWhichChunkColumnHoldsIt(int x, int z, int chunkX, int chunkZ) {
    StorageOrigin origin = new StorageOrigin(OVERWORLD, new BlockPos(x, 64, z));

    assertTrue(origin.isIn(OVERWORLD, new ChunkPos(chunkX, chunkZ)));
  }

  @Test
  void aContainerIsNotInANeighbouringChunk() {
    StorageOrigin origin = new StorageOrigin(OVERWORLD, new BlockPos(8, 64, 8));

    assertFalse(origin.isIn(OVERWORLD, new ChunkPos(1, 0)));
    assertFalse(origin.isIn(OVERWORLD, new ChunkPos(0, 1)));
  }

  @Test
  void theSameChunkColumnInAnotherWorldIsNotThisContainersChunk() {
    StorageOrigin origin = new StorageOrigin(OVERWORLD, new BlockPos(8, 64, 8));

    assertFalse(origin.isIn(NETHER, new ChunkPos(0, 0)));
  }

  @Test
  void noChunkIsNotThisContainersChunk() {
    StorageOrigin origin = new StorageOrigin(OVERWORLD, new BlockPos(8, 64, 8));

    assertFalse(origin.isIn(OVERWORLD, null));
  }

  static Stream<Arguments> missingArguments() {
    return Stream.of(
        missing("world key", () -> new StorageOrigin(null, BlockPos.ORIGIN)),
        missing("position", () -> new StorageOrigin(OVERWORLD, null)),
        missing("world", () -> StorageOrigin.of(null, BlockPos.ORIGIN)));
  }

  private static Arguments missing(String argument, Executable call) {
    return Arguments.of(argument, call);
  }

  @ParameterizedTest(name = "no {0}")
  @MethodSource("missingArguments")
  void aMissingArgumentIsRefused(String argument, Executable call) {
    assertThrows(NullPointerException.class, call);
  }
}
