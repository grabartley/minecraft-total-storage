package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.network.ModNetworkingClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

public final class ContainerSettingsRequests {
  private ContainerSettingsRequests() {}

  public static boolean isOffered() {
    final PlayerEntity player = MinecraftClient.getInstance().player;
    return player != null
        && ContainerSettingsMirror.isOfferedOn(player.currentScreenHandler.syncId);
  }

  public static void send(int syncId) {
    if (ContainerSettingsMirror.isOfferedOn(syncId)) {
      ModNetworkingClient.sendContainerSettingsRequest(syncId);
    }
  }
}
