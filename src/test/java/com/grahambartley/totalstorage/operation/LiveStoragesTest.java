package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProviderResolver;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;

@ExtendWith(MinecraftBootstrap.class)
class LiveStoragesTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final StorageOrigin EAST = new StorageOrigin(OVERWORLD, new BlockPos(4, 64, 0));
  private static final StorageOrigin WEST = new StorageOrigin(OVERWORLD, new BlockPos(-4, 64, 0));
  private static final StorageOrigin GONE = new StorageOrigin(OVERWORLD, new BlockPos(0, 64, 4));

  private final ServerWorld world = mock(ServerWorld.class);

  @SuppressWarnings("unchecked")
  private final Storage<ItemVariant> east = mock(Storage.class);

  @SuppressWarnings("unchecked")
  private final Storage<ItemVariant> west = mock(Storage.class);

  private final LiveStorages live =
      new LiveStorages(
          new StorageProviderResolver(
              (from, pos) -> Map.of(EAST.pos(), east, WEST.pos(), west).get(pos)));

  @BeforeEach
  void setUp() {
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
  }

  @Test
  void onlyContainersStillStandingResolveInTheOrderAsked() {
    assertEquals(List.of(west, east), live.of(world, List.of(WEST, GONE, EAST)));
  }

  @ParameterizedTest
  @NullAndEmptySource
  void nothingToLookUpResolvesToNothing(List<StorageOrigin> origins) {
    assertEquals(List.of(), live.of(world, origins));
  }
}
