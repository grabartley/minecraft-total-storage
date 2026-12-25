package com.grahambartley.totalstorage.lifecycle;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public final class ContainerLifecycleRegistry {
  private final Set<NetworkMembership> networks = new LinkedHashSet<>();

  public void subscribe(NetworkMembership network) {
    Objects.requireNonNull(network, "network");
    networks.add(network);
  }

  public void unsubscribe(NetworkMembership network) {
    networks.remove(network);
  }

  public void containerRemoved(RegistryKey<World> worldKey, BlockPos pos) {
    if (networks.isEmpty() || worldKey == null || pos == null) {
      return;
    }
    final StorageOrigin origin = new StorageOrigin(worldKey, pos);
    for (final NetworkMembership network : subscribers()) {
      network.containerRemoved(origin);
    }
  }

  public void chunkUnloaded(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    if (networks.isEmpty() || worldKey == null || chunkPos == null) {
      return;
    }
    for (final NetworkMembership network : subscribers()) {
      network.chunkUnloaded(worldKey, chunkPos);
    }
  }

  public void chunkLoaded(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    if (networks.isEmpty() || worldKey == null || chunkPos == null) {
      return;
    }
    for (final NetworkMembership network : subscribers()) {
      network.chunkLoaded(worldKey, chunkPos);
    }
  }

  public void containerPlaced(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    if (networks.isEmpty() || worldKey == null || chunkPos == null) {
      return;
    }
    for (final NetworkMembership network : subscribers()) {
      network.containerPlaced(worldKey, chunkPos);
    }
  }

  public boolean isIdle() {
    return networks.isEmpty();
  }

  public boolean isSubscribed(NetworkMembership network) {
    return networks.contains(network);
  }

  public void clear() {
    networks.clear();
  }

  private List<NetworkMembership> subscribers() {
    return List.copyOf(networks);
  }
}
