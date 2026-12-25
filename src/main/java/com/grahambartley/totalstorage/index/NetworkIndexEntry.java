package com.grahambartley.totalstorage.index;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public record NetworkIndexEntry<V>(V variant, long totalCount, List<StorageOrigin> origins) {
  public NetworkIndexEntry {
    Objects.requireNonNull(variant, "variant");
    Objects.requireNonNull(origins, "origins");
    if (totalCount < 0L) {
      throw new IllegalArgumentException("totalCount must not be negative: " + totalCount);
    }
    origins = List.copyOf(origins);
  }

  public static <V> Comparator<NetworkIndexEntry<V>> byKey(Function<V, String> sortKey) {
    Objects.requireNonNull(sortKey, "sortKey");
    return Comparator.<NetworkIndexEntry<V>, String>comparing(
            entry -> Objects.requireNonNull(sortKey.apply(entry.variant()), "sortKey"))
        .thenComparing(Comparator.comparingLong(NetworkIndexEntry<V>::totalCount).reversed())
        .thenComparing(Comparator.comparingInt(NetworkIndexEntry<V>::providerCount).reversed());
  }

  public int providerCount() {
    return origins.size();
  }

  public boolean isHeldBy(StorageOrigin origin) {
    return origins.contains(origin);
  }
}
