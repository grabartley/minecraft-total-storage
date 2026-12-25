package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.index.NetworkIndexSession;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.mutation.ContainerMutationRegistry;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class TerminalCapacityBroadcastTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final BlockPos HERE = new BlockPos(1, 2, 3);
  private static final BlockPos THERE = new BlockPos(9, 2, 3);
  private static final BlockPos CONTAINER = new BlockPos(4, 1, 3);

  private final MinecraftServer server = mock(MinecraftServer.class);
  private final ServerWorld world = mock(ServerWorld.class);
  private final NetworkCapacityService capacities = mock(NetworkCapacityService.class);
  private final MockedStatic<WorldSettings> settings = mockStatic(WorldSettings.class);
  private final TerminalCapacityBroadcast broadcast = new TerminalCapacityBroadcast(capacities);

  @BeforeEach
  void setUp() {
    when(server.getWorld(OVERWORLD)).thenReturn(world);
    when(capacities.measure(any(), any())).thenReturn(NetworkCapacity.EMPTY);
    warnAt(90);
  }

  @AfterEach
  void stopEveryNetwork() {
    settings.close();
    TerminalNetworks.registry().clear();
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 20, 40, 1200, -20})
  void theSweepComesRoundOnceASecond(int ticks) {
    assertTrue(TerminalCapacityBroadcast.INTERVAL.isDue(ticks));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 19, 21, 39, 1199, -1})
  void everyTickBetweenSweepsIsLeftAlone(int ticks) {
    assertFalse(TerminalCapacityBroadcast.INTERVAL.isDue(ticks));
  }

  @Test
  void aNetworkIsMeasuredOnceAndThenLeftAloneWhileNothingMoves() {
    run(HERE, session());

    broadcast.sweep(server);
    broadcast.sweep(server);

    assertMeasured(HERE, 1);
  }

  @Test
  void aNetworkWhoseContentsHaveMovedIsMeasuredAgain() {
    NetworkIndexSession<ItemVariant> session = session();
    run(HERE, session);
    broadcast.sweep(server);

    session.containerChanged(new StorageOrigin(OVERWORLD, CONTAINER));
    broadcast.sweep(server);

    assertMeasured(HERE, 2);
  }

  @Test
  void aRoleChangeMovesTheCapacitySoTheNetworkIsMeasuredAgain() {
    run(HERE, session());
    broadcast.sweep(server);

    TerminalBlockEntity terminal = mock(TerminalBlockEntity.class);
    when(terminal.settings())
        .thenReturn(
            TerminalSettings.defaults().withContainerRole(CONTAINER, ContainerRole.EXCLUDED));
    when(world.getBlockEntity(HERE)).thenReturn(terminal);
    broadcast.sweep(server);

    assertMeasured(HERE, 2);
  }

  @Test
  void aMovedWarningLevelIsCheckedAgainstTheNetworkAgain() {
    run(HERE, session());
    broadcast.sweep(server);

    warnAt(50);
    broadcast.sweep(server);

    assertMeasured(HERE, 2);
  }

  @Test
  void aRebuiltNetworkIsMeasuredAgainEvenThoughItsCounterStartsOver() {
    run(HERE, session());
    broadcast.sweep(server);

    run(HERE, session());
    broadcast.sweep(server);

    assertMeasured(HERE, 2);
  }

  @Test
  void eachNetworkIsRememberedSeparately() {
    NetworkIndexSession<ItemVariant> shared = session();
    run(HERE, shared);
    broadcast.sweep(server);

    run(THERE, shared);
    broadcast.sweep(server);

    assertMeasured(HERE, 1);
    assertMeasured(THERE, 1);
  }

  @Test
  void aNetworkThatStopsIsForgottenSoItIsMeasuredWhenItComesBack() {
    NetworkIndexSession<ItemVariant> session = session();
    run(HERE, session);
    broadcast.sweep(server);
    TerminalNetworks.registry().clear();
    broadcast.sweep(server);

    run(HERE, session);
    broadcast.sweep(server);

    assertMeasured(HERE, 2);
  }

  private void warnAt(int percent) {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.NEAR_CAPACITY_WARNING_PERCENT))
        .thenReturn(percent);
  }

  private void assertMeasured(BlockPos terminal, int times) {
    verify(capacities, times(times)).measure(world, terminal);
  }

  private static void run(BlockPos terminal, NetworkIndexSession<ItemVariant> session) {
    NetworkMembership network = mock(NetworkMembership.class);
    when(network.session()).thenReturn(session);
    TerminalNetworks.registry().activate(new TerminalAddress(OVERWORLD, terminal), network);
  }

  private static NetworkIndexSession<ItemVariant> session() {
    NetworkIndexSession<ItemVariant> session =
        new NetworkIndexSession<>(
            new ContainerMutationRegistry(), origin -> Map.of(), (first, second) -> 0);
    session.begin(List.of(new StorageOrigin(OVERWORLD, CONTAINER)));
    session.index();
    return session;
  }
}
