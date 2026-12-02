package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.Optional;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class TerminalSettingsGate {
  private TerminalSettingsGate() {}

  public static Optional<TerminalSettingsHost> hostOf(ScreenHandler open, int syncId) {
    return open instanceof TerminalSettingsHost host && host.syncId() == syncId
        ? Optional.of(host)
        : Optional.empty();
  }

  public static Optional<TerminalSettingsContext> open(ServerPlayerEntity player, int syncId) {
    if (player == null || !(player.getWorld() instanceof ServerWorld world)) {
      return Optional.empty();
    }
    final TerminalSettingsHost host = hostOf(player.currentScreenHandler, syncId).orElse(null);
    if (host == null || !TerminalOpenGuard.check(world, host.terminal(), player).allowed()) {
      return Optional.empty();
    }
    return TerminalNetworks.power()
        .network(world, host.terminal())
        .map(network -> new TerminalSettingsContext(player, world, host, network));
  }
}
