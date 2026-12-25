package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lifecycle.NextTick;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import net.minecraft.server.MinecraftServer;

public final class TerminalPanelRefresh {
  private static final Object PENDING = new Object();

  private TerminalPanelRefresh() {}

  public static void register() {
    WorldSettings.onChange(
        TotalStorageConfig.MAX_TERMINAL_RADIUS, (server, radius) -> refreshNextTick(server));
    WorldSettings.onChange(
        TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES,
        (server, overrides) -> refreshNextTick(server));
  }

  private static void refreshNextTick(MinecraftServer server) {
    NextTick.queue().submit(PENDING, () -> refreshEveryViewer(server));
  }

  private static void refreshEveryViewer(MinecraftServer server) {
    for (final TerminalAddress terminal : TerminalNetworks.registry().addresses()) {
      TerminalViewerSync.refresh(server, terminal);
    }
  }
}
