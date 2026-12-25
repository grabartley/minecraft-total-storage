package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.lifecycle.LoadedChunks;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerDiscoveryScan;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalLookup;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class QuickStackTargets {

  private final ContainerDiscoveryScan scan;

  public QuickStackTargets() {
    this(new ContainerDiscoveryScan());
  }

  public QuickStackTargets(ContainerDiscoveryScan scan) {
    this.scan = Objects.requireNonNull(scan, "scan");
  }

  public List<QuickStackTarget> around(ServerWorld world, BlockPos centre, int radius) {
    Objects.requireNonNull(world, "world");
    Objects.requireNonNull(centre, "centre");
    final List<StorageProvider> found =
        scan.scan(world, new ScanRegion(centre, radius)).providers();
    if (found.isEmpty()) {
      return List.of();
    }
    final Map<BlockPos, Claim> claimed = claims(world, originsOf(found));
    final List<QuickStackTarget> targets = new ArrayList<>(found.size());
    for (final StorageProvider provider : found) {
      final Claim claim = claimed.get(provider.origin().pos());
      if (claim == null) {
        targets.add(QuickStackTarget.unclaimed(provider));
        continue;
      }
      if (claim.assignment().role() == ContainerRole.EXCLUDED) {
        continue;
      }
      targets.add(QuickStackTarget.of(provider, claim.assignment(), claim.tags()));
    }
    return List.copyOf(targets);
  }

  private static List<StorageOrigin> originsOf(List<StorageProvider> found) {
    final List<StorageOrigin> origins = new ArrayList<>(found.size());
    for (final StorageProvider provider : found) {
      origins.add(provider.origin());
    }
    return List.copyOf(origins);
  }

  private static Map<BlockPos, Claim> claims(ServerWorld world, List<StorageOrigin> nearby) {
    final Map<BlockPos, Claim> claims = new HashMap<>();
    for (final TerminalAddress address : TerminalNetworks.holdingAny(nearby)) {
      if (!address.worldKey().equals(world.getRegistryKey())
          || !LoadedChunks.holds(world, address.pos())) {
        continue;
      }
      final NetworkMembership network = TerminalNetworks.registry().find(address).orElse(null);
      if (network == null) {
        continue;
      }
      TerminalLookup.settingsAt(world, address.pos())
          .ifPresent(settings -> recordClaims(claims, network, nearby, settings));
    }
    return claims;
  }

  private static void recordClaims(
      Map<BlockPos, Claim> claims,
      NetworkMembership network,
      List<StorageOrigin> nearby,
      TerminalSettings settings) {
    final Set<StorageOrigin> held = new HashSet<>(network.containers());
    for (final StorageOrigin origin : nearby) {
      if (!held.contains(origin)) {
        continue;
      }
      final ContainerAssignment assignment = settings.assignmentFor(origin.pos());
      if (assignment.isDefault()) {
        continue;
      }
      claims.merge(origin.pos(), new Claim(assignment, settings.tags()), Claim::strictest);
    }
  }

  private record Claim(ContainerAssignment assignment, NetworkTagSet tags) {
    public Claim {
      Objects.requireNonNull(assignment, "assignment");
      tags = tags == null ? NetworkTagSet.defaults() : tags;
    }

    public Claim strictest(Claim other) {
      if (other == null || rank(assignment.role()) >= rank(other.assignment().role())) {
        return this;
      }
      return other;
    }

    private static int rank(ContainerRole role) {
      return switch (role) {
        case EXCLUDED -> 2;
        case FILTERED -> 1;
        case GENERAL -> 0;
      };
    }
  }
}
