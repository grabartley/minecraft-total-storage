package com.grahambartley.totalstorage.claim;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;

public final class ContainerClaims {
  private final Map<BlockPos, BlockPos> owners = new HashMap<>();
  private final Runnable changed;

  public ContainerClaims(Runnable changed) {
    this.changed = Objects.requireNonNull(changed, "changed");
  }

  public static ContainerClaims fromLongs(long[] packed, Runnable changed) {
    Objects.requireNonNull(packed, "packed");
    final ContainerClaims claims = new ContainerClaims(changed);
    for (int index = 0; index + 1 < packed.length; index += 2) {
      claims.owners.put(BlockPos.fromLong(packed[index]), BlockPos.fromLong(packed[index + 1]));
    }
    return claims;
  }

  public long[] toLongs() {
    final long[] packed = new long[owners.size() * 2];
    int index = 0;
    for (final Map.Entry<BlockPos, BlockPos> claim : owners.entrySet()) {
      packed[index++] = claim.getKey().asLong();
      packed[index++] = claim.getValue().asLong();
    }
    return packed;
  }

  public Optional<BlockPos> ownerOf(BlockPos container) {
    return Optional.ofNullable(owners.get(container));
  }

  public int size() {
    return owners.size();
  }

  public boolean claim(
      BlockPos terminal, Collection<BlockPos> footprint, Predicate<BlockPos> ownerIsLive) {
    Objects.requireNonNull(terminal, "terminal");
    Objects.requireNonNull(footprint, "footprint");
    Objects.requireNonNull(ownerIsLive, "ownerIsLive");
    for (final BlockPos container : footprint) {
      final BlockPos owner = owners.get(container);
      if (owner != null && !owner.equals(terminal) && ownerIsLive.test(owner)) {
        return false;
      }
    }
    final BlockPos held = terminal.toImmutable();
    boolean moved = false;
    for (final BlockPos container : footprint) {
      moved |= !held.equals(owners.put(container.toImmutable(), held));
    }
    if (moved) {
      changed.run();
    }
    return true;
  }

  public List<BlockPos> release(BlockPos terminal) {
    return releaseUnless(terminal, container -> false);
  }

  public List<BlockPos> releaseUnless(BlockPos terminal, Predicate<BlockPos> kept) {
    Objects.requireNonNull(terminal, "terminal");
    Objects.requireNonNull(kept, "kept");
    final List<BlockPos> released = new ArrayList<>();
    final Iterator<Map.Entry<BlockPos, BlockPos>> claims = owners.entrySet().iterator();
    while (claims.hasNext()) {
      final Map.Entry<BlockPos, BlockPos> claim = claims.next();
      if (claim.getValue().equals(terminal) && !kept.test(claim.getKey())) {
        released.add(claim.getKey());
        claims.remove();
      }
    }
    if (!released.isEmpty()) {
      changed.run();
    }
    return List.copyOf(released);
  }

  public boolean releaseContainer(BlockPos container) {
    if (owners.remove(container) == null) {
      return false;
    }
    changed.run();
    return true;
  }
}
