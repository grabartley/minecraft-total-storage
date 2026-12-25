package com.grahambartley.totalstorage.lock;

import com.grahambartley.totalstorage.network.ModNetworkingClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.slot.Slot;

public final class LockedSlotState {
  private static final int LEFT_BUTTON = 0;
  private static final int NOT_LOCKABLE = -1;

  private LockedSlotState() {}

  public static boolean isLocked(Slot slot) {
    final PlayerEntity player = MinecraftClient.getInstance().player;
    final int index = lockableIndex(slot);
    return player != null
        && index != NOT_LOCKABLE
        && LockedSlotsAttachment.get(player).isLocked(index);
  }

  public static boolean isLockable(Slot slot) {
    return lockableIndex(slot) != NOT_LOCKABLE;
  }

  public static boolean isLockToggle(int button, boolean altDown) {
    return altDown && button == LEFT_BUTTON;
  }

  public static boolean explainsLock(Slot slot, boolean altDown) {
    return altDown && isLocked(slot);
  }

  public static void requestToggle(Slot slot) {
    final int index = lockableIndex(slot);
    if (index != NOT_LOCKABLE) {
      ModNetworkingClient.sendLockToggle(index);
    }
  }

  private static int lockableIndex(Slot slot) {
    if (slot == null || !(slot.inventory instanceof PlayerInventory)) {
      return NOT_LOCKABLE;
    }
    final int index = slot.getIndex();
    return LockedSlots.isValidSlot(index) ? index : NOT_LOCKABLE;
  }
}
