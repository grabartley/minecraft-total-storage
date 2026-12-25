package com.grahambartley.totalstorage.screen;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.config.client.api.SyncedSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.network.ModNetworkingClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

public final class ScreenButtonRequests {
  private ScreenButtonRequests() {}

  public static boolean isQuickStackOffered() {
    return SyncedSettings.received(TotalStorageConfig.SPEC);
  }

  public static boolean isQuickStackAvailable() {
    return SyncedSettings.value(TotalStorageConfig.QUICK_STACK_ENABLED);
  }

  public static void sendQuickStack() {
    if (isQuickStackOffered() && isQuickStackAvailable()) {
      ModNetworkingClient.sendQuickStackRequest();
    }
  }

  public static boolean isSortAvailable() {
    return SyncedSettings.received(TotalStorageConfig.SPEC)
        && SyncedSettings.value(TotalStorageConfig.SORT_BUTTON_ENABLED);
  }

  public static boolean isSortOffered() {
    return isSortAvailable() && ClientSettings.value(TotalStorageConfig.SORT_BUTTON_VISIBLE);
  }

  public static boolean maySortBeOffered() {
    return !SyncedSettings.received(TotalStorageConfig.SPEC) || isSortOffered();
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
