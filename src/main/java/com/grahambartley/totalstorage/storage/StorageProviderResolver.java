package com.grahambartley.totalstorage.storage;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class StorageProviderResolver {
  private final BiFunction<World, BlockPos, Storage<ItemVariant>> lookup;

  public StorageProviderResolver() {
    this((world, pos) -> ItemStorage.SIDED.find(world, pos, null));
  }

  public StorageProviderResolver(BiFunction<World, BlockPos, Storage<ItemVariant>> lookup) {
    this.lookup = Objects.requireNonNull(lookup, "lookup");
  }

  public Optional<StorageProvider> resolve(World world, BlockPos pos) {
    return resolve(world, pos, ContainerRole.DEFAULT);
  }

  public Optional<StorageProvider> resolve(World world, BlockPos pos, ContainerRole role) {
    Objects.requireNonNull(world, "world");
    Objects.requireNonNull(pos, "pos");
    Objects.requireNonNull(role, "role");
    Storage<ItemVariant> storage = lookup.apply(world, pos);
    if (storage == null) {
      return Optional.empty();
    }
    return Optional.of(new StorageProvider(StorageOrigin.of(world, pos), storage, role));
  }

  public Optional<StorageProvider> resolve(World world, StorageOrigin origin, ContainerRole role) {
    Objects.requireNonNull(world, "world");
    if (origin == null || !origin.worldKey().equals(world.getRegistryKey())) {
      return Optional.empty();
    }
    return resolve(world, origin.pos(), role);
  }

  public Optional<StorageProvider> revalidate(World world, StorageProvider provider) {
    Objects.requireNonNull(provider, "provider");
    return resolve(world, provider.origin(), provider.role());
  }
}
