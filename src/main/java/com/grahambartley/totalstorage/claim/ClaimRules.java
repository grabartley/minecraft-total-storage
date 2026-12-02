package com.grahambartley.totalstorage.claim;

import com.grahambartley.totalstorage.storage.ScanRegion;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public final class ClaimRules {
  private ClaimRules() {}

  public static List<BlockPos> footprint(BlockPos pos, Optional<Direction> partnerSide) {
    return partnerSide.map(side -> List.of(pos, pos.offset(side))).orElseGet(() -> List.of(pos));
  }

  public static boolean ownerIsLive(
      boolean ownerChunkLoaded, BooleanSupplier ownerIsPoweredTerminal) {
    return !ownerChunkLoaded || ownerIsPoweredTerminal.getAsBoolean();
  }

  public static boolean keeps(boolean seenByScan, boolean inRegion, boolean chunkLoaded) {
    return seenByScan || (inRegion && !chunkLoaded);
  }

  public static boolean reaches(ScanRegion region, Collection<BlockPos> containers) {
    return containers.stream().anyMatch(region::contains);
  }
}
