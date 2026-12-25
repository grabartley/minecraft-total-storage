package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.config.ClientConfigMirror;
import com.grahambartley.totalstorage.config.ClientPreferencesStore;
import com.grahambartley.totalstorage.network.ModNetworkingClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

public final class ScreenButtonRequests {
  private ScreenButtonRequests() {}

  public static boolean isQuickStackOffered() {
    return ClientConfigMirror.hasReceived();
  }

  public static boolean isQuickStackAvailable() {
    return ClientConfigMirror.current().quickStackEnabled();
  }

  public static void sendQuickStack() {
    if (isQuickStackOffered() && isQuickStackAvailable()) {
      ModNetworkingClient.sendQuickStackRequest();
    }
  }

  public static boolean isSortAvailable() {
    return ClientConfigMirror.hasReceived() && ClientConfigMirror.current().sortButtonEnabled();
  }

  public static boolean isSortOffered() {
    return isSortAvailable() && ClientPreferencesStore.current().sortButtonVisible();
  }

  public static boolean maySortBeOffered() {
    return !ClientConfigMirror.hasReceived() || isSortOffered();
  }

  public static boolean sendSort(int syncId) {
    if (!isSortAvailable()) {
      return false;
    }
    ModNetworkingClient.sendSortRequest(syncId);
    return true;
  }

  public static boolean isContainerSettingsOffered() {
    final PlayerEntity player = MinecraftClient.getInstance().player;
    return player != null && isContainerSettingsOfferedOn(player.currentScreenHandler.syncId);
  }

  public static void sendContainerSettings(int syncId) {
    if (isContainerSettingsOfferedOn(syncId)) {
      ModNetworkingClient.sendContainerSettingsRequest(syncId);
    }
  }

  private static boolean isContainerSettingsOfferedOn(int syncId) {
    return ScreenReply.CONTAINER_SETTINGS.valueFor(syncId).isPresent();
  }
}
