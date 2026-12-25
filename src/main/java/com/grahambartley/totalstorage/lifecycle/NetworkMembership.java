package com.grahambartley.totalstorage.lifecycle;

import com.grahambartley.totalstorage.claim.ContainerOwnership;
import com.grahambartley.totalstorage.index.NetworkIndex;
import com.grahambartley.totalstorage.index.NetworkIndexSession;
import com.grahambartley.totalstorage.storage.ContainerDiscoveryScan;
import com.grahambartley.totalstorage.storage.ContainerScanResult;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.terminal.ContainerRoleEviction;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public final class NetworkMembership {
  private final ServerWorld world;
  private final ScanRegion region;
  private final NetworkIndexSession<ItemVariant> session;
  private final ContainerDiscoveryScan discovery;
  private final ContainerLifecycleRegistry lifecycle;
  private final ContainerRoleEviction roles;
  private final ContainerShapes shapes = new ContainerShapes();
  private OptionalInt rescannedAt = OptionalInt.empty();

  private List<StorageOrigin> positionedFrom = List.of();
  private Map<BlockPos, StorageOrigin> byPosition = Map.of();

  public NetworkMembership(
      ServerWorld world,
      ScanRegion region,
      NetworkIndexSession<ItemVariant> session,
      ContainerDiscoveryScan discovery,
      ContainerLifecycleRegistry lifecycle) {
    this.world = Objects.requireNonNull(world, "world");
    this.region = Objects.requireNonNull(region, "region");
    this.session = Objects.requireNonNull(session, "session");
    this.discovery = Objects.requireNonNull(discovery, "discovery");
    this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle");
    this.roles = new ContainerRoleEviction(this.world, this.region.center());
  }

  public static NetworkMembership around(ServerWorld world, ScanRegion region) {
    return new NetworkMembership(
        world,
        region,
        NetworkIndexSession.forWorld(world),
        new ContainerDiscoveryScan(),
        ContainerLifecycle.registry());
  }

  public void powerOn() {
    final ContainerScanResult scan = scan();
    shapes.remember(scan);
    session.begin(scan);
    lifecycle.subscribe(this);
  }

  public void powerOff() {
    lifecycle.unsubscribe(this);
    session.end();
    shapes.clear();
    rescannedAt = OptionalInt.empty();
  }

  public void rescan() {
    if (!session.isActive()) {
      return;
    }
    final ContainerScanResult scan = scan();
    session.reconcile(scan);
    shapes.reshaped(scan).forEach(session::containerChanged);
  }

  public NetworkIndex<ItemVariant> index() {
    return session.index();
  }

  public NetworkIndexSession<ItemVariant> session() {
    return session;
  }

  public ScanRegion region() {
    return region;
  }

  public boolean reaches(BlockPos container) {
    return session.isWatching(StorageOrigin.of(world, container));
  }

  public Map<BlockPos, StorageOrigin> containersByPosition() {
    final List<StorageOrigin> current = containers();
    if (current != positionedFrom) {
      final Map<BlockPos, StorageOrigin> positioned = new LinkedHashMap<>();
      for (final StorageOrigin origin : current) {
        positioned.put(origin.pos(), origin);
      }
      byPosition = Collections.unmodifiableMap(positioned);
      positionedFrom = current;
    }
    return byPosition;
  }

  public List<StorageOrigin> containers() {
    return session.watchedContainers();
  }

  public void containerRemoved(StorageOrigin origin) {
    session.drop(origin);
    roles.containerRemoved(origin);
  }

  public void chunkUnloaded(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    session.dropChunk(worldKey, chunkPos);
  }

  public void chunkLoaded(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    rescanIfReached(worldKey, chunkPos);
  }

  public void containerPlaced(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    rescanIfReached(worldKey, chunkPos);
  }

  private void rescanIfReached(RegistryKey<World> worldKey, ChunkPos chunkPos) {
    if (!session.isActive()
        || !world.getRegistryKey().equals(worldKey)
        || !region.touchesChunk(chunkPos)) {
      return;
    }
    final OptionalInt now = OptionalInt.of(world.getServer().getTicks());
    if (now.equals(rescannedAt)) {
      return;
    }
    rescannedAt = now;
    rescan();
  }

  private ContainerScanResult scan() {
    return ContainerOwnership.claim(world, region, discovery.scan(world, region));
  }
}
