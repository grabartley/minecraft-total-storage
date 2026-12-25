package com.grahambartley.totalstorage.lock;

import net.minecraft.entity.player.PlayerEntity;

public final class LockToggleService {
  private LockToggleService() {}

  public static LockToggleOutcome toggle(PlayerEntity player, int slot) {
    if (player == null || !LockedSlots.isValidSlot(slot)) {
      return LockToggleOutcome.REJECTED;
    }
    return LockedSlotsAttachment.toggle(player, slot).isLocked(slot)
        ? LockToggleOutcome.LOCKED
        : LockToggleOutcome.UNLOCKED;
  }
}
