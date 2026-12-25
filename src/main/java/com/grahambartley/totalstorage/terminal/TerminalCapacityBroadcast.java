package com.grahambartley.totalstorage.terminal;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.index.NetworkIndexSession;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.lifecycle.TickInterval;
import com.grahambartley.totalstorage.storage.ContainerAssignments;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

public final class TerminalCapacityBroadcast {
  public static final TickInterval INTERVAL = new TickInterval(20);

  private final NetworkCapacityService capacities;
  private final Map<TerminalAddress, Stamp> measuredAt = new HashMap<>();

  private int lastWarningPercent = -1;

  public TerminalCapacityBroadcast() {
    this(new NetworkCapacityService());
  }

  public TerminalCapacityBroadcast(NetworkCapacityService capacities) {
    this.capacities = Objects.requireNonNull(capacities, "capacities");
  }

  public void register() {
    ServerTickEvents.END_SERVER_TICK.register(this::tick);
  }

  public void sweep(MinecraftServer server) {
    final List<TerminalAddress> running = TerminalNetworks.registry().addresses();
    measuredAt.keySet().retainAll(running);
    final int warningPercent =
        WorldSettings.value(TotalStorageConfig.NEAR_CAPACITY_WARNING_PERCENT);
    final boolean thresholdMoved = warningPercent != lastWarningPercent;
    lastWarningPercent = warningPercent;
    for (final TerminalAddress terminal : running) {
      final NetworkMembership network = TerminalNetworks.registry().find(terminal).orElse(null);
      final ServerWorld world = server.getWorld(terminal.worldKey());
      if (network == null || world == null) {
        continue;
      }
      final Stamp stamp =
          Stamp.of(
              network.session(), TerminalLookup.settingsAt(world, terminal.pos()).orElse(null));
      if (!thresholdMoved && stamp.equals(measuredAt.get(terminal))) {
        continue;
      }
      TerminalCapacitySignal.show(
          world,
          terminal.pos(),
          TerminalCapacitySignal.warns(
              world.getBlockState(terminal.pos()),
              capacities.measure(world, terminal.pos()),
              warningPercent));
      measuredAt.put(terminal, stamp);
    }
  }

  private void tick(MinecraftServer server) {
    if (server == null || !INTERVAL.isDue(server.getTicks())) {
      return;
    }
    sweep(server);
  }

  private record Stamp(
      NetworkIndexSession<?> session, int invalidations, ContainerAssignments containers) {
    public Stamp {
      Objects.requireNonNull(session, "session");
      containers = containers == null ? ContainerAssignments.empty() : containers;
    }

    static Stamp of(NetworkIndexSession<?> session, TerminalSettings settings) {
      return new Stamp(
          session,
          session.invalidationCount(),
          settings == null ? ContainerAssignments.empty() : settings.containers());
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      return other instanceof Stamp stamp
          && stamp.session == session
          && stamp.invalidations == invalidations
          && stamp.containers.equals(containers);
    }

    @Override
    public int hashCode() {
      return Objects.hash(System.identityHashCode(session), invalidations, containers);
    }
  }
}
