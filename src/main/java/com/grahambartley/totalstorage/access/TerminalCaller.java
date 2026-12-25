package com.grahambartley.totalstorage.access;

import com.grahambartley.totalstorage.terminal.TerminalLookup;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public record TerminalCaller(Optional<UUID> player, boolean operator) {
  private static final TerminalCaller NOBODY = new TerminalCaller(Optional.empty(), false);

  public TerminalCaller {
    player = player == null ? Optional.empty() : player;
  }

  public static TerminalCaller of(PlayerEntity asking) {
    if (asking == null) {
      return NOBODY;
    }
    return new TerminalCaller(
        Optional.of(asking.getUuid()), TerminalAccessService.isOperator(asking));
  }

  public static TerminalCaller of(PlayerEntity asking, boolean operator) {
    return asking == null
        ? new TerminalCaller(Optional.empty(), operator)
        : new TerminalCaller(Optional.of(asking.getUuid()), operator);
  }

  public boolean mayAdminister(TerminalSettings settings) {
    return TerminalAccessRules.mayAdminister(settings, player.orElse(null), operator);
  }

  public boolean mayAdminister(ServerWorld world, BlockPos terminal) {
    return world != null
        && terminal != null
        && TerminalLookup.settingsAt(world, terminal).map(this::mayAdminister).orElse(false);
  }

  public boolean mayOpen(TerminalSettings settings) {
    return TerminalAccessRules.decide(settings, player.orElse(null), operator).allowed();
  }

  public boolean maySeeMembership(TerminalSettings settings) {
    return operator || mayOpen(settings);
  }
}
