package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.network.NetworkSettingsPayload;
import com.grahambartley.totalstorage.network.NetworkSettingsRequestPayload;
import com.grahambartley.totalstorage.terminal.NetworkSettingsService;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import java.util.Objects;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public final class TerminalSettingsService {
  private final NetworkSettingsService settings;

  public TerminalSettingsService() {
    this(new NetworkSettingsService());
  }

  public TerminalSettingsService(NetworkSettingsService settings) {
    this.settings = Objects.requireNonNull(settings, "settings");
  }

  public boolean request(ServerPlayerEntity player, NetworkSettingsRequestPayload payload) {
    if (payload == null) {
      return false;
    }
    final TerminalSettingsContext context =
        TerminalSettingsContext.open(player, payload.syncId()).orElse(null);
    if (context == null) {
      return false;
    }
    context.host().settings().showing(payload.window());
    send(player, context.host());
    return true;
  }

  public boolean refresh(ServerPlayerEntity player) {
    if (player == null
        || !(player.currentScreenHandler instanceof TerminalSettingsHost host)
        || !host.settings().isOpen()) {
      return false;
    }
    send(player, host);
    return true;
  }

  public NetworkSettingsView viewFor(ServerPlayerEntity player, TerminalSettingsHost host) {
    Objects.requireNonNull(player, "player");
    Objects.requireNonNull(host, "host");
    return settings.viewFor(
        player, host.terminal(), host.settings().window(), host.settings().focus());
  }

  private void send(ServerPlayerEntity player, TerminalSettingsHost host) {
    ServerPlayNetworking.send(
        player, new NetworkSettingsPayload(host.syncId(), viewFor(player, host)));
  }
}
