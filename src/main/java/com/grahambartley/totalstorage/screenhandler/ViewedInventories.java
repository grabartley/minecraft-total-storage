package com.grahambartley.totalstorage.screenhandler;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.DoubleInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;

public final class ViewedInventories {
  private ViewedInventories() {}

  public static boolean showAny(List<Slot> slots, Set<Inventory> changed) {
    if (slots == null || changed == null || changed.isEmpty()) {
      return false;
    }
    Inventory checked = null;
    for (final Slot slot : slots) {
      if (slot.inventory == checked) {
        continue;
      }
      checked = slot.inventory;
      if (changed.contains(checked) || isHalfOf(checked, changed)) {
        return true;
      }
    }
    return false;
  }

  public static List<BlockPos> containersOf(List<Slot> slots) {
    for (final Slot slot : slots) {
      if (!(slot.inventory instanceof PlayerInventory)) {
        return positionsOf(slot.inventory);
      }
    }
    return List.of();
  }

  private static List<BlockPos> positionsOf(Inventory inventory) {
    if (inventory instanceof DoubleInventory doubled) {
      return Stream.of(doubled.first, doubled.second)
          .flatMap(half -> positionsOf(half).stream())
          .toList();
    }
    return inventory instanceof BlockEntity blockEntity ? List.of(blockEntity.getPos()) : List.of();
  }

  private static boolean isHalfOf(Inventory shown, Set<Inventory> changed) {
    if (!(shown instanceof DoubleInventory doubled)) {
      return false;
    }
    for (final Inventory inventory : changed) {
      if (doubled.isPart(inventory)) {
        return true;
      }
    }
    return false;
  }
}
