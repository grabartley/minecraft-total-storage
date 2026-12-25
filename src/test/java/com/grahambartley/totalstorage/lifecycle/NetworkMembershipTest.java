package com.grahambartley.totalstorage.lifecycle;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.index.NetworkIndexSession;
import com.grahambartley.totalstorage.mutation.ContainerMutationRegistry;
import com.grahambartley.totalstorage.storage.ContainerDiscoveryScan;
import com.grahambartley.totalstorage.storage.ContainerScanResult;
import com.grahambartley.totalstorage.storage.ScanRegion;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkMembershipTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final RegistryKey<World> NETHER =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "the_nether"));
  private static final ScanRegion REGION = new ScanRegion(new BlockPos(8, 64, 8), 4);
  private static final ChunkPos REACHED = new ChunkPos(0, 0);
  private static final ChunkPos OUT_OF_REACH = new ChunkPos(5, 5);

  private final ServerWorld world = mock(ServerWorld.class);
  private final MinecraftServer server = mock(MinecraftServer.class);
  private final ContainerDiscoveryScan discovery = mock(ContainerDiscoveryScan.class);
  private final NetworkMembership network =
      new NetworkMembership(
          world,
          REGION,
          new NetworkIndexSession<ItemVariant>(
              new ContainerMutationRegistry(), origin -> Map.of(), (first, second) -> 0),
          discovery,
          new ContainerLifecycleRegistry());

  @BeforeEach
  void setUp() {
    final PersistentStateManager saved = mock(PersistentStateManager.class);
    when(saved.getOrCreate(any(), anyString()))
        .thenAnswer(call -> call.<PersistentState.Type<?>>getArgument(0).constructor().get());
    when(world.getPersistentStateManager()).thenReturn(saved);
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
    when(world.getServer()).thenReturn(server);
    when(discovery.scan(world, REGION)).thenReturn(ContainerScanResult.empty());
  }

  static Stream<Arguments> tickSequences() {
    return Stream.of(
        Arguments.of(List.of(0), 1),
        Arguments.of(List.of(Integer.MAX_VALUE), 1),
        Arguments.of(List.of(7, 7, 7, 7), 1),
        Arguments.of(List.of(1, 1, 2, 2, 3), 3),
        Arguments.of(List.of(5, 6, 5), 3));
  }

  @ParameterizedTest(name = "chunks loaded at ticks {0}: {1} scans")
  @MethodSource("tickSequences")
  void chunksLoadingInTheSameTickShareOneScan(List<Integer> ticks, int scans) {
    powerOn();

    for (final int tick : ticks) {
      when(server.getTicks()).thenReturn(tick);
      network.chunkLoaded(OVERWORLD, REACHED);
    }

    assertScans(scans);
  }

  @Test
  void aChunkLoadAndAPlacedContainerInTheSameTickShareOneScan() {
    powerOn();

    network.chunkLoaded(OVERWORLD, REACHED);
    network.containerPlaced(OVERWORLD, REACHED);

    assertScans(1);
  }

  @ParameterizedTest(name = "tick {0}")
  @ValueSource(ints = {0, 42})
  void aNetworkPoweredOffAndOnAgainScansTheSameTickAgain(int tick) {
    when(server.getTicks()).thenReturn(tick);
    powerOn();
    network.chunkLoaded(OVERWORLD, REACHED);
    network.powerOff();
    powerOn();

    network.chunkLoaded(OVERWORLD, REACHED);

    assertScans(1);
  }

  @Test
  void aChunkTheNetworkDoesNotReachIsNotScanned() {
    powerOn();

    network.chunkLoaded(OVERWORLD, OUT_OF_REACH);
    network.chunkLoaded(NETHER, REACHED);
    network.containerPlaced(OVERWORLD, OUT_OF_REACH);
    network.containerPlaced(NETHER, REACHED);

    assertScans(0);
  }

  @Test
  void aNetworkThatIsOffIsNotScanned() {
    powerOn();
    network.powerOff();

    network.chunkLoaded(OVERWORLD, REACHED);
    network.containerPlaced(OVERWORLD, REACHED);

    assertScans(0);
  }

  private void powerOn() {
    network.powerOn();
    clearInvocations(discovery);
  }

  private void assertScans(int expected) {
    verify(discovery, times(expected)).scan(world, REGION);
  }
}
