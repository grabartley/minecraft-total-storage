package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.config.ServerConfigChanges;
import com.grahambartley.totalstorage.config.ServerConfigListener;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.Map;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;

public final class ContainerEligibilityRefresh implements ServerConfigListener {
  private static final ContainerEligibilityRefresh SHARED =
      new ContainerEligibilityRefresh(TerminalNetworks.power());

  private final TerminalPower power;
  private Map<String, Boolean> seen = Map.of();

  ContainerEligibilityRefresh(TerminalPower power) {
    this.power = Objects.requireNonNull(power, "power");
  }

  public static ContainerEligibilityRefresh shared() {
    return SHARED;
  }

  public static void register() {
    ServerConfigChanges.subscribe(SHARED);
  }

  public void seed(TotalStorageConfig config) {
    seen = config.containerEligibilityOverrides();
  }

  @Override
  public void serverConfigChanged(MinecraftServer server, TotalStorageConfig config) {
    if (server == null || config == null || config.containerEligibilityOverrides().equals(seen)) {
      return;
    }
    seed(config);
    power.rescanAll(server);
  }
}
