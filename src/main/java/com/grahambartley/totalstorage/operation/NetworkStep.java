package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.mutation.ContainerMutationRegistry;
import com.grahambartley.totalstorage.mutation.ContainerMutationWitness;
import com.grahambartley.totalstorage.screenhandler.ContainerViewerSync;
import com.grahambartley.totalstorage.screenhandler.TerminalViewerSync;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import com.grahambartley.totalstorage.transaction.NetworkOperation;
import com.grahambartley.totalstorage.transaction.NetworkTransactions;
import com.grahambartley.totalstorage.transaction.OperationResult;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class NetworkStep {
  private NetworkStep() {}

  public static <T> OperationResult<T> run(
      MinecraftServer server,
      Collection<StorageOrigin> watched,
      UUID actor,
      NetworkOperation<T> operation) {
    Objects.requireNonNull(operation, "operation");
    final OperationResult<T> result;
    final List<StorageOrigin> changed;
    try (ContainerMutationWitness witness =
        ContainerMutationWitness.over(ContainerMutationRegistry.shared(), watched)) {
      result = NetworkTransactions.runner().run(operation);
      changed = List.copyOf(witness.changed());
    }
    resync(server, changed, actor);
    return result;
  }

  public static int resync(
      MinecraftServer server, Collection<StorageOrigin> changed, UUID actingPlayer) {
    if (server == null || changed == null || changed.isEmpty()) {
      return 0;
    }
    return resyncTerminals(server, changed, actingPlayer)
        + ContainerViewerSync.resyncOrigins(server, changed);
  }

  private static int resyncTerminals(
      MinecraftServer server, Collection<StorageOrigin> changed, UUID actingPlayer) {
    int resynced = 0;
    for (final TerminalAddress terminal : TerminalNetworks.holdingAny(changed)) {
      for (final ServerPlayerEntity viewer : TerminalViewerSync.playersOn(server, terminal)) {
        if (viewer.getUuid().equals(actingPlayer)) {
          continue;
        }
        TerminalResync.of(viewer);
        resynced++;
      }
    }
    return resynced;
  }
}
