package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.Collection;
import java.util.List;

public final class TerminalNetworks {
  private static final TerminalNetworkRegistry<NetworkMembership> REGISTRY =
      new TerminalNetworkRegistry<>();
  private static final TerminalPower POWER = new TerminalPower(REGISTRY);

  private static final TerminalsHolding<NetworkMembership> HOLDING =
      new TerminalsHolding<>(REGISTRY, NetworkMembership::containers);

  private TerminalNetworks() {}

  public static TerminalNetworkRegistry<NetworkMembership> registry() {
    return REGISTRY;
  }

  public static List<TerminalAddress> holdingAny(Collection<StorageOrigin> origins) {
    return HOLDING.any(origins);
  }

  public static TerminalPower power() {
    return POWER;
  }
}
