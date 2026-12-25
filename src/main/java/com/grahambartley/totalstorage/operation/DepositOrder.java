package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.filter.FilterCandidate;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;

public final class DepositOrder<V> {
  private static final int GENERAL_OFFSET = ContainerContents.values().length;

  private final BlockPos terminal;
  private final Map<BlockPos, StorageOrigin> containers;
  private final TerminalSettings settings;
  private final ContainerOccupancy<V> occupancy;
  private final Function<V, FilterCandidate> candidates;
  private final Predicate<DepositTarget> offered;
  private final Map<V, List<StorageOrigin>> orders = new HashMap<>();

  public DepositOrder(
      BlockPos terminal,
      Map<BlockPos, StorageOrigin> containers,
      TerminalSettings settings,
      ContainerOccupancy<V> occupancy,
      Function<V, FilterCandidate> candidates) {
    this(terminal, containers, settings, occupancy, candidates, target -> true);
  }

  public DepositOrder(
      BlockPos terminal,
      Map<BlockPos, StorageOrigin> containers,
      TerminalSettings settings,
      ContainerOccupancy<V> occupancy,
      Function<V, FilterCandidate> candidates,
      Predicate<DepositTarget> offered) {
    this.terminal = Objects.requireNonNull(terminal, "terminal");
    this.containers = Objects.requireNonNull(containers, "containers");
    this.settings = Objects.requireNonNull(settings, "settings");
    this.occupancy = Objects.requireNonNull(occupancy, "occupancy");
    this.candidates = Objects.requireNonNull(candidates, "candidates");
    this.offered = Objects.requireNonNull(offered, "offered");
  }

  public List<StorageOrigin> forVariant(V variant) {
    Objects.requireNonNull(variant, "variant");
    return orders.computeIfAbsent(variant, this::order);
  }

  public void stored(StorageOrigin container, V variant) {
    if (occupancy.stored(container, variant)) {
      orders.clear();
    }
  }

  private List<StorageOrigin> order(V variant) {
    final FilterCandidate candidate = candidates.apply(variant);
    final List<DepositTarget> targets = new ArrayList<>(containers.size());
    for (final Map.Entry<BlockPos, StorageOrigin> container : containers.entrySet()) {
      targets.add(
          new DepositTarget(
              container.getKey(),
              settings.roleFor(container.getKey()),
              settings.filterFor(container.getKey()),
              occupancy.contentsOf(container.getValue(), variant)));
    }
    final Set<String> tags = VariantTags.of(settings.tags(), candidate);
    return targets.stream()
        .filter(offered)
        .filter(target -> target.accepts(candidate.identifier(), tags))
        .sorted(
            Comparator.<DepositTarget>comparingInt(DepositOrder::rung)
                .thenComparingDouble(target -> terminal.getSquaredDistance(target.container()))
                .thenComparingLong(target -> target.container().asLong()))
        .map(target -> containers.get(target.container()))
        .toList();
  }

  private static int rung(DepositTarget target) {
    final int offset = target.role() == ContainerRole.FILTERED ? 0 : GENERAL_OFFSET;
    return offset + target.contents().preference();
  }
}
