package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsGate;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class TerminalOperationGate {
  private TerminalOperationGate() {}

  public static Optional<TerminalOperationContext> open(ServerPlayerEntity player, int syncId) {
    return TerminalSettingsGate.open(player, syncId)
        .flatMap(
            context ->
                context.host() instanceof TerminalScreenHandler terminal
                    ? Optional.of(
                        new TerminalOperationContext(
                            context.player(), context.world(), terminal, context.network()))
                    : Optional.empty());
  }
}
