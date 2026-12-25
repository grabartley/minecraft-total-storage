package com.grahambartley.totalstorage.storage;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.TotalStorage;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class NetworkEligibility {
  private static final TagKey<Block> NETWORK_INELIGIBLE =
      TagKey.of(RegistryKeys.BLOCK, Identifier.of(TotalStorage.MOD_ID, "network_ineligible"));

  private final Supplier<Map<Identifier, Boolean>> overrides;

  public NetworkEligibility() {
    this(() -> WorldSettings.value(TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES));
  }

  public NetworkEligibility(Supplier<Map<Identifier, Boolean>> overrides) {
    this.overrides = Objects.requireNonNull(overrides, "overrides");
  }

  public boolean allowsBlockAt(World world, BlockPos pos) {
    Objects.requireNonNull(world, "world");
    Objects.requireNonNull(pos, "pos");
    final BlockState state = world.getBlockState(pos);
    return overrides
        .get()
        .getOrDefault(Registries.BLOCK.getId(state.getBlock()), !state.isIn(NETWORK_INELIGIBLE));
  }
}
