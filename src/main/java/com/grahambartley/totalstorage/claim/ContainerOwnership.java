package com.grahambartley.totalstorage.claim;

import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.lifecycle.LoadedChunks;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.BlockStorageOrigin;
import com.grahambartley.totalstorage.storage.ContainerScanResult;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoubleBlockProperties;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ContainerOwnership {
  private ContainerOwnership() {}

  public static Optional<BlockPos> ownerOf(ServerWorld world, BlockPos container) {
    return ContainerClaimState.claimsIn(world).ownerOf(container);
  }

  public static ContainerScanResult claim(
      ServerWorld world, ScanRegion region, ContainerScanResult scan) {
    final ContainerClaims claims = ContainerClaimState.claimsIn(world);
    final BlockPos terminal = region.center();
    final List<StorageProvider> owned = new ArrayList<>();
    final Set<BlockPos> seen = new HashSet<>();
    for (final StorageProvider provider : scan.providers()) {
      if (!(provider.origin() instanceof BlockStorageOrigin block)) {
        owned.add(provider);
        continue;
      }
      final List<BlockPos> footprint =
          ClaimRules.footprint(block.pos(), partnerSide(world.getBlockState(block.pos())));
      if (claims.claim(terminal, footprint, owner -> ownerIsLive(world, owner))) {
        owned.add(provider);
        seen.addAll(footprint);
      }
    }
    final List<BlockPos> released =
        claims.releaseUnless(
            terminal,
            container ->
                ClaimRules.keeps(
                    seen.contains(container),
                    region.contains(container),
                    LoadedChunks.holds(world, container)));
    offer(world, terminal, released);
    return scan.withProviders(owned);
  }

  public static void release(ServerWorld world, BlockPos terminal) {
    offer(world, terminal, ContainerClaimState.claimsIn(world).release(terminal));
  }

  public static void containerRemoved(ServerWorld world, BlockPos container) {
    ContainerClaimState.claimsIn(world).releaseContainer(container);
  }

  private static boolean ownerIsLive(ServerWorld world, BlockPos owner) {
    final boolean loaded = LoadedChunks.holds(world, owner);
    return ClaimRules.ownerIsLive(loaded, loaded && isPoweredTerminal(world.getBlockState(owner)));
  }

  private static Optional<Direction> partnerSide(BlockState state) {
    return state.getBlock() instanceof ChestBlock
            && ChestBlock.getDoubleBlockType(state) != DoubleBlockProperties.Type.SINGLE
        ? Optional.of(ChestBlock.getFacing(state))
        : Optional.empty();
  }

  private static boolean isPoweredTerminal(BlockState state) {
    return state.getBlock() instanceof TerminalBlock && state.get(TerminalBlock.POWERED);
  }

  private static void offer(ServerWorld world, BlockPos releasedBy, List<BlockPos> released) {
    if (released.isEmpty()) {
      return;
    }
    for (final TerminalAddress address : TerminalNetworks.registry().addresses()) {
      if (!address.worldKey().equals(world.getRegistryKey()) || address.pos().equals(releasedBy)) {
        continue;
      }
      TerminalNetworks.registry()
          .find(address)
          .filter(network -> ClaimRules.reaches(network.region(), released))
          .ifPresent(NetworkMembership::rescan);
    }
  }
}
