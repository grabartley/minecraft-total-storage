package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.filter.FuzzySearchAttachment;
import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.network.TagPanelPayload;
import com.grahambartley.totalstorage.network.TagPanelRequestPayload;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import com.grahambartley.totalstorage.terminal.NetworkTagViewService;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

public final class TerminalTagPanelService {
  private final NetworkTagViewService views;

  public TerminalTagPanelService() {
    this(new NetworkTagViewService());
  }

  public TerminalTagPanelService(NetworkTagViewService views) {
    this.views = Objects.requireNonNull(views, "views");
  }

  public boolean request(ServerPlayerEntity player, TagPanelRequestPayload payload) {
    if (payload == null) {
      return false;
    }
    if (!payload.open()) {
      return closed(player, payload.syncId());
    }
    final TerminalSettingsContext context =
        TerminalSettingsContext.open(player, payload.syncId()).orElse(null);
    if (context == null) {
      return false;
    }
    context.host().tags().requested(true, payload.subject());
    send(player, context.host(), viewFor(player, context.host()));
    return true;
  }

  public boolean refresh(ServerPlayerEntity player) {
    final TerminalSettingsHost handler = openPanelOf(player);
    if (handler == null) {
      return false;
    }
    send(player, handler, viewFor(player, handler));
    return true;
  }

  public boolean contentsChanged(ServerPlayerEntity player) {
    final TerminalSettingsHost handler = openPanelOf(player);
    if (handler == null) {
      return false;
    }
    final NetworkTagView view = viewFor(player, handler);
    if (!handler.tags().differsFromLastSent(view)) {
      return false;
    }
    send(player, handler, view);
    return true;
  }

  private static TerminalSettingsHost openPanelOf(ServerPlayerEntity player) {
    return player != null
            && player.currentScreenHandler instanceof TerminalSettingsHost handler
            && handler.tags().isOpen()
        ? handler
        : null;
  }

  public NetworkTagView viewFor(ServerPlayerEntity player, TerminalSettingsHost handler) {
    Objects.requireNonNull(player, "player");
    Objects.requireNonNull(handler, "handler");
    return views.viewFor(
        player, handler.terminal(), handler.tags().subject(), searchOf(player, handler));
  }

  private static ItemFilter searchOf(ServerPlayerEntity player, TerminalSettingsHost handler) {
    return ItemFilter.ofQuery(handler.searchQuery()).withFuzzy(FuzzySearchAttachment.get(player));
  }

  private static void send(
      ServerPlayerEntity player, TerminalSettingsHost handler, NetworkTagView view) {
    ServerPlayNetworking.send(player, new TagPanelPayload(handler.syncId(), view));
    handler.tags().sent(view);
  }

  private static boolean closed(ServerPlayerEntity player, int syncId) {
    if (player == null) {
      return false;
    }
    final Optional<TerminalSettingsHost> host =
        TerminalSettingsContext.hostOf(player.currentScreenHandler, syncId);
    host.ifPresent(open -> open.tags().closed());
    return host.isPresent();
  }
}
