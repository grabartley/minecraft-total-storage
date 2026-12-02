package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import java.util.Objects;
import java.util.Optional;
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
}
