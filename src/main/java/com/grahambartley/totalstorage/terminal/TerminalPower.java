package com.grahambartley.totalstorage.terminal;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.ModSounds;
import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.claim.ContainerOwnership;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ScanRegion;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;

public final class TerminalPower {
  private final TerminalNetworkRegistry<NetworkMembership> registry;

  public TerminalPower(TerminalNetworkRegistry<NetworkMembership> registry) {
    this.registry = Objects.requireNonNull(registry, "registry");
  }

  public Optional<NetworkMembership> network(ServerWorld world, BlockPos pos) {
    return world == null || pos == null
        ? Optional.empty()
        : registry.find(TerminalAddress.of(world, pos));
  }

  public boolean isActive(ServerWorld world, BlockPos pos) {
    return network(world, pos).isPresent();
  }

  public void signalChanged(ServerWorld world, BlockPos pos, BlockState state) {
    if (world == null || pos == null || state == null) {
      return;
    }
    final boolean receiving = world.isReceivingRedstonePower(pos);
    if (receiving == state.get(TerminalBlock.POWERED)) {
      return;
    }
    world.setBlockState(
        pos,
        state.with(TerminalBlock.POWERED, receiving).with(TerminalBlock.NEAR_CAPACITY, false),
        Block.NOTIFY_ALL);
    if (receiving) {
      activate(world, pos);
      ContainerHighlightService.poweredOn(world, pos);
    } else {
      shutDown(world, pos);
    }
    world.playSound(
        null,
        pos,
        receiving ? ModSounds.TERMINAL_POWER_ON : ModSounds.TERMINAL_POWER_OFF,
        SoundCategory.BLOCKS,
        0.6f,
        1.0f);
  }

  public void loaded(ServerWorld world, BlockPos pos, BlockState state) {
    if (world == null || pos == null || state == null || !state.contains(TerminalBlock.POWERED)) {
      return;
    }
    if (state.get(TerminalBlock.POWERED)) {
      activate(world, pos);
      return;
    }
    TerminalCapacitySignal.show(world, pos, false);
    shutDown(world, pos);
  }

  public void removed(ServerWorld world, BlockPos pos) {
    shutDown(world, pos);
  }

  public int containerCount(ServerWorld world, BlockPos pos) {
    return network(world, pos).map(network -> network.containers().size()).orElse(0);
  }

  public void rescan(ServerWorld world, BlockPos pos) {
    if (world == null || pos == null || !isActive(world, pos)) {
      return;
    }
    rebuild(world, pos);
  }

  public void rescanIfRegionChanged(ServerWorld world, BlockPos pos) {
    if (world == null || pos == null) {
      return;
    }
    final NetworkMembership running = registry.find(TerminalAddress.of(world, pos)).orElse(null);
    if (running == null || running.region().equals(scanRegion(world, pos))) {
      return;
    }
    rebuild(world, pos);
  }

  public void rescanAll(MinecraftServer server) {
    forEachRunning(server, this::rescan);
  }

  public void rescanAllIfRegionChanged(MinecraftServer server) {
    forEachRunning(server, this::rescanIfRegionChanged);
  }

  public void shutDownAll() {
    registry.clear().forEach(NetworkMembership::powerOff);
  }

  private void forEachRunning(MinecraftServer server, BiConsumer<ServerWorld, BlockPos> visit) {
    if (server == null) {
      return;
    }
    for (final TerminalAddress address : registry.addresses()) {
      final ServerWorld world = server.getWorld(address.worldKey());
      if (world != null) {
        visit.accept(world, address.pos());
      }
    }
  }

  private void rebuild(ServerWorld world, BlockPos pos) {
    deactivate(world, pos);
    activate(world, pos);
  }

  private void activate(ServerWorld world, BlockPos pos) {
    final TerminalAddress address = TerminalAddress.of(world, pos);
    if (registry.isActive(address)) {
      return;
    }
    final NetworkMembership network = NetworkMembership.around(world, scanRegion(world, pos));
    network.powerOn();
    registry.activate(address, network).ifPresent(NetworkMembership::powerOff);
  }

  private void deactivate(ServerWorld world, BlockPos pos) {
    if (world == null || pos == null) {
      return;
    }
    registry.deactivate(TerminalAddress.of(world, pos)).ifPresent(NetworkMembership::powerOff);
  }

  private void shutDown(ServerWorld world, BlockPos pos) {
    if (world == null || pos == null) {
      return;
    }
    deactivate(world, pos);
    ContainerOwnership.release(world, pos);
  }

  private static ScanRegion scanRegion(ServerWorld world, BlockPos pos) {
    final int configured =
        world.getBlockEntity(pos) instanceof TerminalBlockEntity terminal
            ? terminal.settings().radius()
            : TerminalSettings.DEFAULT_RADIUS;
    return new ScanRegion(
        pos,
        TerminalRadius.effective(
            configured, WorldSettings.value(TotalStorageConfig.MAX_TERMINAL_RADIUS)));
  }
}
