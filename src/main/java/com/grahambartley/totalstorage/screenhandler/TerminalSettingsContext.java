package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import java.util.Objects;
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
}
