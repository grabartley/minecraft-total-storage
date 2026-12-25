package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public final class TerminalNetworkRegistry<N> {
  private final Map<TerminalAddress, N> active = new LinkedHashMap<>();

  public Optional<N> activate(TerminalAddress address, N network) {
    Objects.requireNonNull(address, "address");
    Objects.requireNonNull(network, "network");
    return Optional.ofNullable(active.put(address, network));
  }

  public Optional<N> deactivate(TerminalAddress address) {
    return address == null ? Optional.empty() : Optional.ofNullable(active.remove(address));
  }

  public Optional<N> find(TerminalAddress address) {
    return address == null ? Optional.empty() : Optional.ofNullable(active.get(address));
  }

  public boolean isActive(TerminalAddress address) {
    return address != null && active.containsKey(address);
  }

  public int activeCount() {
    return active.size();
  }

  public List<TerminalAddress> addresses() {
    return List.copyOf(active.keySet());
  }

  public List<TerminalAddress> holdingAny(
      Collection<StorageOrigin> origins, Function<N, Collection<StorageOrigin>> containersOf) {
    Objects.requireNonNull(containersOf, "containersOf");
    if (origins == null || origins.isEmpty()) {
      return List.of();
    }
    final Set<StorageOrigin> wanted = new HashSet<>(origins);
    return active.entrySet().stream()
        .filter(entry -> holdsAny(containersOf.apply(entry.getValue()), wanted))
        .map(Map.Entry::getKey)
        .toList();
  }

  private static boolean holdsAny(Collection<StorageOrigin> containers, Set<StorageOrigin> wanted) {
    return containers != null && containers.stream().anyMatch(wanted::contains);
  }

  public List<N> clear() {
    final List<N> cleared = new ArrayList<>(active.values());
    active.clear();
    return List.copyOf(cleared);
  }
}
