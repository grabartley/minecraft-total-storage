package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.filter.FilterCandidateFactory;
import com.grahambartley.totalstorage.index.NetworkIndex;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.storage.StorageProviderResolver;
import com.grahambartley.totalstorage.terminal.TerminalLookup;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class DepositPlan {
  private final ServerWorld world;
  private final DepositOrder<ItemVariant> order;
  private final StorageProviderResolver resolver;
  private final Map<StorageOrigin, Optional<Storage<ItemVariant>>> storages = new HashMap<>();

  private DepositPlan(
      ServerWorld world,
      BlockPos terminal,
      TerminalSettings settings,
      Map<BlockPos, StorageOrigin> containers,
      NetworkIndex<ItemVariant> index,
      StorageProviderResolver resolver,
      FilterCandidateFactory candidates) {
    this.world = Objects.requireNonNull(world, "world");
    Objects.requireNonNull(candidates, "candidates");
    this.order =
        new DepositOrder<>(
            terminal, containers, settings, new ContainerOccupancy<>(index), candidates::of);
    this.resolver = Objects.requireNonNull(resolver, "resolver");
  }

  public static DepositPlan of(ServerWorld world, BlockPos terminal, NetworkMembership network) {
    Objects.requireNonNull(terminal, "terminal");
    Objects.requireNonNull(network, "network");
    return new DepositPlan(
        world,
        terminal,
        TerminalLookup.settingsAt(world, terminal).orElseGet(TerminalSettings::defaults),
        network.containersByPosition(),
        network.index(),
        new StorageProviderResolver(),
        new FilterCandidateFactory());
  }

  public List<StorageOrigin> destinationsFor(ItemVariant variant) {
    if (variant == null || variant.isBlank()) {
      return List.of();
    }
    return order.forVariant(variant);
  }

  public Optional<Storage<ItemVariant>> storageOf(StorageOrigin container) {
    return storages.computeIfAbsent(
        container,
        key -> resolver.resolve(world, key, ContainerRole.DEFAULT).map(StorageProvider::storage));
  }

  public void stored(StorageOrigin container, ItemVariant variant) {
    order.stored(container, variant);
  }
}
