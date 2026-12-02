package com.grahambartley.totalstorage.screen;

public final class ContainerSettingsMirror {
  public static final int NO_SCREEN = -1;

  private static int offeredSyncId = NO_SCREEN;

  private ContainerSettingsMirror() {}

  public static void offered(int syncId) {
    offeredSyncId = syncId;
  }

  public static boolean isOfferedOn(int syncId) {
    return offeredSyncId != NO_SCREEN && offeredSyncId == syncId;
  }

  public static void clear() {
    offeredSyncId = NO_SCREEN;
  }
}
