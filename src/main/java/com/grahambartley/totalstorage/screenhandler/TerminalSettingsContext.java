package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public record TerminalSettingsContext(
    ServerPlayerEntity player,
    ServerWorld world,
    TerminalSettingsHost host,
    NetworkMembership network) {
  public TerminalSettingsContext {
    Objects.requireNonNull(player, "player");
    Objects.requireNonNull(world, "world");
    Objects.requireNonNull(host, "host");
    Objects.requireNonNull(network, "network");
  }

  public BlockPos terminal() {
    return host.terminal();
  }

  public boolean coversTheWholeTerminal() {
    return covers(host.settings().focus(), Optional.empty());
  }

  public boolean covers(BlockPos container) {
    return covers(host.settings().focus(), Optional.of(container));
  }

  public static boolean covers(Optional<BlockPos> focus, Optional<BlockPos> edited) {
    return focus.isEmpty() || focus.equals(edited);
  }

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
