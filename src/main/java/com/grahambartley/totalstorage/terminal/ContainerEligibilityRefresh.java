package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.config.ServerConfigChanges;
import com.grahambartley.totalstorage.config.ServerConfigListener;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.Map;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;

public final class ContainerEligibilityRefresh implements ServerConfigListener {
  private static final ContainerEligibilityRefresh INSTANCE =
      new ContainerEligibilityRefresh(TerminalNetworks.power());

  private final TerminalPower power;
  private Map<String, Boolean> seen = Map.of();

  public ContainerEligibilityRefresh(TerminalPower power) {
    this.power = Objects.requireNonNull(power, "power");
  }

  public static void register() {
    ServerConfigChanges.subscribe(INSTANCE);
  }

  public static void seedFrom(TotalStorageConfig config) {
    INSTANCE.seed(config);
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
