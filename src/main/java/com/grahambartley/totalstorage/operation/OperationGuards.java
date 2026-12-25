package com.grahambartley.totalstorage.operation;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class OperationGuards {
  private static final OperationGuards COOLDOWNS = new OperationGuards();

  private final Map<UUID, Map<ExpensiveOperation, Long>> lastRun = new HashMap<>();

  public static OperationGuards cooldowns() {
    return COOLDOWNS;
  }

  public static void register() {
    ServerPlayConnectionEvents.DISCONNECT.register(
        (handler, server) -> COOLDOWNS.forget(handler.getPlayer().getUuid()));
  }

  public static Optional<Text> refuse(ServerPlayerEntity player, ExpensiveOperation operation) {
    if (player == null || player.getServer() == null) {
      return Optional.empty();
    }
    final int cooldown = WorldSettings.value(TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS);
    final long tick = player.getServer().getTicks();
    if (COOLDOWNS.claim(player.getUuid(), operation, tick, cooldown)) {
      return Optional.empty();
    }
    return Optional.of(
        OperationMessages.rateLimited(
            operation, COOLDOWNS.remaining(player.getUuid(), operation, tick, cooldown)));
  }

  public static boolean allows(ServerPlayerEntity player, ExpensiveOperation operation) {
    final Optional<Text> refusal = refuse(player, operation);
    refusal.ifPresent(message -> TerminalNotice.partial(player, message));
    return refusal.isEmpty();
  }

  boolean claim(UUID player, ExpensiveOperation operation, long tick, int cooldownTicks) {
    Objects.requireNonNull(player, "player");
    Objects.requireNonNull(operation, "operation");
    if (cooldownTicks <= 0) {
      return true;
    }
    final Map<ExpensiveOperation, Long> byOperation =
        lastRun.computeIfAbsent(player, key -> new HashMap<>());
    final Long previous = byOperation.get(operation);
    if (previous != null && tick - previous < cooldownTicks && tick >= previous) {
      return false;
    }
    byOperation.put(operation, tick);
    return true;
  }

  long remaining(UUID player, ExpensiveOperation operation, long tick, int cooldownTicks) {
    Objects.requireNonNull(player, "player");
    Objects.requireNonNull(operation, "operation");
    final Map<ExpensiveOperation, Long> byOperation = lastRun.get(player);
    final Long previous = byOperation == null ? null : byOperation.get(operation);
    if (cooldownTicks <= 0 || previous == null || tick < previous) {
      return 0L;
    }
    return Math.max(0L, cooldownTicks - (tick - previous));
  }

  void forget(UUID player) {
    lastRun.remove(player);
  }

  public void clear() {
    lastRun.clear();
  }
}
