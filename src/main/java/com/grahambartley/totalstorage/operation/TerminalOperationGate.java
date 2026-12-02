package com.grahambartley.totalstorage.operation;

import com.grahambartley.totalstorage.screenhandler.TerminalScreenHandler;
import com.grahambartley.totalstorage.screenhandler.TerminalSettingsGate;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;

public final class TerminalOperationGate {
  private TerminalOperationGate() {}

  public static Optional<TerminalOperationContext> open(ServerPlayerEntity player, int syncId) {
    return TerminalSettingsGate.open(player, syncId)
        .filter(context -> context.host() instanceof TerminalScreenHandler)
        .map(
            context ->
                new TerminalOperationContext(
                    context.player(),
                    context.world(),
                    (TerminalScreenHandler) context.host(),
                    context.network()));
  }
}
