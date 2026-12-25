package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.TotalStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import net.minecraft.text.Text;

public enum ScreenButton {
  QUICK_STACK(
      IconButtonSprites.QUICK_STACK,
      "quick_stack",
      ScreenButtonRequests::isQuickStackOffered,
      ScreenButtonRequests::isQuickStackAvailable,
      syncId -> ScreenButtonRequests.sendQuickStack()),
  SORT(
      IconButtonSprites.SORT,
      "sort",
      ScreenButtonRequests::isSortOffered,
      ScreenButtonRequests::isSortAvailable,
      ScreenButtonRequests::sendSort),
  CONTAINER_SETTINGS(
      IconButtonSprites.CONTAINER_SETTINGS,
      "container_settings",
      ScreenButtonRequests::isContainerSettingsOffered,
      ScreenButtonRequests::isContainerSettingsOffered,
      ScreenButtonRequests::sendContainerSettings);

  private final IconButtonSprites sprites;
  private final String translationSuffix;
  private final BooleanSupplier offered;
  private final BooleanSupplier available;
  private final IntConsumer press;

  ScreenButton(
      IconButtonSprites sprites,
      String translationSuffix,
      BooleanSupplier offered,
      BooleanSupplier available,
      IntConsumer press) {
    this.sprites = sprites;
    this.translationSuffix = translationSuffix;
    this.offered = offered;
    this.available = available;
    this.press = press;
  }

  public IconButtonSprites sprites() {
    return sprites;
  }

  public Text label() {
    return Text.translatable("screen." + TotalStorage.MOD_ID + ".button." + translationSuffix);
  }

  public boolean isOffered() {
    return offered.getAsBoolean();
  }

  public boolean isAvailable() {
    return available.getAsBoolean();
  }

  public void press(int syncId) {
    press.accept(syncId);
  }

  public static List<ScreenButton> carriedBy(boolean playerInventory, boolean sortable) {
    final List<ScreenButton> buttons = new ArrayList<>(values().length);
    if (playerInventory) {
      buttons.add(QUICK_STACK);
    }
    if (sortable) {
      buttons.add(SORT);
    }
    if (!playerInventory) {
      buttons.add(CONTAINER_SETTINGS);
    }
    return List.copyOf(buttons);
  }
}
