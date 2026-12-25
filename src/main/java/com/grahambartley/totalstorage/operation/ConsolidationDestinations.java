package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.filter.FilterCandidateFactory;
import com.grahambartley.totalstorage.index.NetworkIndex;
import com.grahambartley.totalstorage.index.NetworkIndexEntry;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

public final class ConsolidationDestinations {
  private final FilterCandidateFactory candidates;

  public ConsolidationDestinations() {
    this(new FilterCandidateFactory());
  }

  public ConsolidationDestinations(FilterCandidateFactory candidates) {
    this.candidates = Objects.requireNonNull(candidates, "candidates");
  }

  public List<StorageOrigin> forVariant(
      NetworkOperationContext context, NetworkMembership network, ItemVariant variant) {
    Objects.requireNonNull(context, "context");
    Objects.requireNonNull(network, "network");
    if (variant == null || variant.isBlank()) {
      return List.of();
    }
    final NetworkIndex<ItemVariant> index = network.index();
    if (!index.contains(variant)) {
      return List.of();
    }
    return new DepositOrder<>(
            context.terminal(),
            network.containersByPosition(),
            context.settings(),
            new ContainerOccupancy<>(index),
            candidates::of,
            ConsolidationDestinations::gathersInto)
        .forVariant(variant);
  }

  private static boolean gathersInto(DepositTarget target) {
    return target.role() == ContainerRole.FILTERED
        || target.contents() == ContainerContents.HOLDS_ITEM;
  }

  public List<StorageOrigin> holdersOf(
      NetworkOperationContext context, NetworkMembership network, ItemVariant variant) {
    Objects.requireNonNull(context, "context");
    Objects.requireNonNull(network, "network");
    final NetworkIndexEntry<ItemVariant> held = network.index().entry(variant).orElse(null);
    if (held == null) {
      return List.of();
    }
    final TerminalSettings settings = context.settings();
    final List<StorageOrigin> holders = new ArrayList<>(held.providerCount());
    for (final StorageOrigin origin : held.origins()) {
      if (settings.roleFor(origin.pos()) != ContainerRole.EXCLUDED) {
        holders.add(origin);
      }
    }
    return List.copyOf(holders);
  }
}
