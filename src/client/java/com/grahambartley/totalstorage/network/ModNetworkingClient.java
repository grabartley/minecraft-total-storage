package com.grahambartley.totalstorage.network;

import com.grahambartley.totalstorage.config.ClientConfigMirror;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.filter.TagCombinationMode;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.operation.WithdrawDestination;
import com.grahambartley.totalstorage.render.ContainerHighlights;
import com.grahambartley.totalstorage.screen.ScreenMirror;
import com.grahambartley.totalstorage.screen.ScreenReply;
import com.grahambartley.totalstorage.screen.TerminalNoticeMirror;
import com.grahambartley.totalstorage.screen.TerminalOperationMirror;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.tag.TagSetImportMode;
import com.grahambartley.totalstorage.terminal.TerminalAction;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.util.math.BlockPos;

public final class ModNetworkingClient {
  private ModNetworkingClient() {}

  public static void register() {
    ClientConfigurationNetworking.registerGlobalReceiver(
        ClientModPresencePayload.ID, (payload, context) -> {});
    ClientPlayNetworking.registerGlobalReceiver(
        ConfigSyncPayload.ID,
        (payload, context) ->
            context.client().execute(() -> ClientConfigMirror.accept(payload.config())));
    ClientPlayNetworking.registerGlobalReceiver(
        ListingPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(() -> ScreenMirror.LISTING.accept(payload.syncId(), payload.page())));
    ClientPlayNetworking.registerGlobalReceiver(
        NetworkSettingsPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(() -> ScreenMirror.SETTINGS.accept(payload.syncId(), payload.view())));
    ClientPlayNetworking.registerGlobalReceiver(
        ContainerHighlightPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(
                    () ->
                        ContainerHighlights.show(
                            payload.containers(), payload.ticks(), payload.located())));
    ClientPlayNetworking.registerGlobalReceiver(
        ContainerSettingsOfferPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(() -> ScreenReply.CONTAINER_SETTINGS.accept(payload.syncId(), payload)));
    ClientPlayNetworking.registerGlobalReceiver(
        TagPanelPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(() -> ScreenMirror.TAGS.accept(payload.syncId(), payload.view())));
    ClientPlayNetworking.registerGlobalReceiver(
        TagSourcesPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(() -> ScreenReply.TAG_SOURCES.accept(payload.syncId(), payload)));
    ClientPlayNetworking.registerGlobalReceiver(
        TerminalNoticePayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(
                    () ->
                        TerminalNoticeMirror.accept(
                            payload.syncId(),
                            payload.tone(),
                            payload.headline(),
                            payload.message())));
    ClientPlayNetworking.registerGlobalReceiver(
        NetworkOperationStatusPayload.ID,
        (payload, context) ->
            context
                .client()
                .execute(
                    () ->
                        TerminalOperationMirror.accept(
                            payload.syncId(),
                            payload.operation(),
                            payload.phase(),
                            payload.percentDone())));
    ClientPlayNetworking.registerGlobalReceiver(
        TerminalTrustReplyPayload.ID,
        (payload, context) ->
            context.client().execute(() -> ScreenReply.TRUST.accept(payload.syncId(), payload)));
    ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register(
        (client, world) -> ContainerHighlights.clear());
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, client) -> {
          ClientConfigMirror.clear();
          ScreenMirror.LISTING.closed();
          ScreenMirror.SETTINGS.closed();
          ScreenMirror.TAGS.closed();
          ScreenReply.CONTAINER_SETTINGS.clear();
          ScreenReply.TAG_SOURCES.clear();
          ContainerHighlights.clear();
          TerminalNoticeMirror.clear();
          TerminalOperationMirror.clear();
          ScreenReply.TRUST.clear();
        });
  }

  public static void sendLockToggle(int slot) {
    ClientPlayNetworking.send(new LockTogglePayload(slot));
  }

  public static void sendFuzzySearch(boolean enabled) {
    ClientPlayNetworking.send(new FuzzySearchPayload(enabled));
  }

  public static void sendConfigEdit(TotalStorageConfig config) {
    ClientPlayNetworking.send(new ConfigEditPayload(config));
  }

  public static void sendWithdrawRequest(
      int syncId, ItemVariant variant, int amount, WithdrawDestination destination) {
    ClientPlayNetworking.send(new WithdrawRequestPayload(syncId, variant, amount, destination));
  }

  public static void sendDepositRequest(DepositRequestPayload request) {
    ClientPlayNetworking.send(request);
  }

  public static void sendSortRequest(int syncId) {
    ClientPlayNetworking.send(new SortRequestPayload(syncId));
  }

  public static void sendQuickStackRequest() {
    ClientPlayNetworking.send(new QuickStackRequestPayload());
  }

  public static void sendDepositAllRequest(int syncId) {
    ClientPlayNetworking.send(new DepositAllRequestPayload(syncId));
  }

  public static void sendSettingsRequest(int syncId, int offset, int length) {
    ClientPlayNetworking.send(NetworkSettingsRequestPayload.showing(syncId, offset, length));
  }

  public static void sendRadiusEdit(int syncId, int blocks) {
    ClientPlayNetworking.send(new TerminalRadiusEditPayload(syncId, blocks));
  }

  public static void sendAccessEdit(int syncId, TerminalAccessMode mode) {
    ClientPlayNetworking.send(new TerminalAccessEditPayload(syncId, mode));
  }

  public static void sendRoleEdit(int syncId, BlockPos container, ContainerRole role) {
    ClientPlayNetworking.send(new ContainerRoleEditPayload(syncId, container, role));
  }

  public static void sendContainerSettingsRequest(int syncId) {
    ClientPlayNetworking.send(new ContainerSettingsRequestPayload(syncId));
  }

  public static void sendContainerLocate(int syncId, BlockPos container) {
    ClientPlayNetworking.send(new ContainerLocatePayload(syncId, container));
  }

  public static void sendContainerName(int syncId, BlockPos container, String name) {
    ClientPlayNetworking.send(new ContainerNameEditPayload(syncId, container, name));
  }

  public static void sendContainerFilterTag(
      int syncId, BlockPos container, String tagId, boolean accepted) {
    ClientPlayNetworking.send(new ContainerFilterEditPayload(syncId, container, tagId, accepted));
  }

  public static void sendTerminalAction(int syncId, TerminalAction action) {
    ClientPlayNetworking.send(new TerminalActionPayload(syncId, action));
  }

  public static void sendTagPanelRequest(int syncId) {
    ClientPlayNetworking.send(TagPanelRequestPayload.opened(syncId));
  }

  public static void sendTagPanelRequest(int syncId, ItemVariant subject) {
    ClientPlayNetworking.send(TagPanelRequestPayload.forItem(syncId, subject));
  }

  public static void sendTagCreate(int syncId, String name) {
    ClientPlayNetworking.send(TagEditPayload.create(syncId, name));
  }

  public static void sendTagRename(int syncId, String tagId, String name) {
    ClientPlayNetworking.send(TagEditPayload.rename(syncId, tagId, name));
  }

  public static void sendTagDelete(int syncId, String tagId) {
    ClientPlayNetworking.send(TagEditPayload.delete(syncId, tagId));
  }

  public static void sendTagAssign(int syncId, String tagId, ItemVariant item, boolean assigned) {
    ClientPlayNetworking.send(TagEditPayload.assign(syncId, tagId, item, assigned));
  }

  public static void sendTagSourcesRequest(int syncId) {
    ClientPlayNetworking.send(new TagSourcesRequestPayload(syncId));
  }

  public static void sendTagSetCopy(int syncId, BlockPos source, TagSetImportMode mode) {
    ClientPlayNetworking.send(new TagSetCopyPayload(syncId, source, mode));
  }

  public static void sendTagAssignMatching(int syncId, String tagId) {
    ClientPlayNetworking.send(TagEditPayload.assignMatching(syncId, tagId));
  }

  public static void sendListingRequest(
      int syncId, ListingWindow window, String search, TagCombinationMode mode, Set<String> tags) {
    ClientPlayNetworking.send(
        new ListingRequestPayload(syncId, window.offset(), window.length(), search, mode, tags));
  }

  public static void sendTrustEdit(int syncId, String player, boolean trusted) {
    ClientPlayNetworking.send(new TerminalTrustEditPayload(syncId, player, trusted));
  }
}
