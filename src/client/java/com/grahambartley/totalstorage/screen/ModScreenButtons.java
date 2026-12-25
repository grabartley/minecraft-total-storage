package com.grahambartley.totalstorage.screen;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.totalstorage.config.ScreenButtonAnchor;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lock.LockedSlotsAttachment;
import com.grahambartley.totalstorage.sort.ScreenSortPolicy;
import com.grahambartley.totalstorage.sort.SortableSlots;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

public final class ModScreenButtons {
  private ModScreenButtons() {}

  public static void register() {
    ScreenEvents.AFTER_INIT.register(
        (client, screen, width, height) -> {
          if (screen instanceof HandledScreen<?> handled) {
            addEveryButtonThisScreenCarries(handled);
          }
        });
  }

  private static void addEveryButtonThisScreenCarries(HandledScreen<?> screen) {
    final List<ScreenButton> carried =
        ScreenButton.carriedBy(
            screen instanceof InventoryScreen, isSortable(screen.getScreenHandler()));
    if (carried.isEmpty()) {
      return;
    }
    final List<ScreenIconButton> widgets =
        carried.stream().map(button -> widgetFor(screen, button)).toList();
    final Map<Integer, ScreenButtonLayout> layouts = new HashMap<>();
    place(screen, layouts, carried, widgets);
    Screens.getButtons(screen).addAll(widgets);
    ScreenEvents.remove(screen).register(removed -> ScreenReply.CONTAINER_SETTINGS.clear());
    ScreenEvents.beforeRender(screen)
        .register(
            (rendered, context, mouseX, mouseY, delta) -> place(screen, layouts, carried, widgets));
  }

  private static boolean isSortable(ScreenHandler handler) {
    final PlayerEntity player = MinecraftClient.getInstance().player;
    return player != null
        && ScreenButtonRequests.maySortBeOffered()
        && ScreenSortPolicy.allowsHandler(handler)
        && SortableSlots.resolve(handler, player, LockedSlotsAttachment.get(player)).isPresent();
  }

  private static ScreenButtonAnchor anchorFor(HandledScreen<?> screen, int carried) {
    final ScreenButtonAnchor chosen = ClientSettings.value(TotalStorageConfig.SCREEN_BUTTON_ANCHOR);
    if (chosen != ScreenButtonAnchor.INSIDE_TOP_RIGHT) {
      return chosen;
    }
    if (carried > 1) {
      return ScreenButtonAnchor.OUTSIDE_TOP_RIGHT;
    }
    return ScreenButtonLayout.isBandClear(ScreenPanel.of(screen), slotCorners(screen))
        ? chosen
        : ScreenButtonAnchor.OUTSIDE_TOP_RIGHT;
  }

  private static List<ScreenButtonLayout.Spot> slotCorners(HandledScreen<?> screen) {
    final ScreenPanel panel = ScreenPanel.of(screen);
    return screen.getScreenHandler().slots.stream().map(slot -> cornerOf(panel, slot)).toList();
  }

  private static ScreenButtonLayout.Spot cornerOf(ScreenPanel panel, Slot slot) {
    return new ScreenButtonLayout.Spot(panel.x() + slot.x - 1, panel.y() + slot.y - 1);
  }

  private static ScreenIconButton widgetFor(HandledScreen<?> screen, ScreenButton button) {
    return new ScreenIconButton(
        button.sprites(), button.label(), () -> button.press(screen.getScreenHandler().syncId));
  }

  private static void place(
      HandledScreen<?> screen,
      Map<Integer, ScreenButtonLayout> layouts,
      List<ScreenButton> carried,
      List<ScreenIconButton> widgets) {
    final List<Integer> places =
        ScreenButtonLayout.placesOf(carried.stream().map(ScreenButton::isOffered).toList());
    final int offered =
        (int) places.stream().filter(place -> place != ScreenButtonLayout.NO_PLACE).count();
    final List<ScreenButtonLayout.Spot> spots =
        layouts
            .computeIfAbsent(
                offered, count -> new ScreenButtonLayout(anchorFor(screen, count), count))
            .spots(ScreenPanel.of(screen), screen.width, screen.height, effectsDrawnBeside(screen));
    for (int index = 0; index < widgets.size(); index++) {
      final ScreenIconButton widget = widgets.get(index);
      final int place = places.get(index);
      widget.visible = place != ScreenButtonLayout.NO_PLACE;
      widget.active = carried.get(index).isAvailable();
      if (widget.visible) {
        widget.setPosition(spots.get(place).x(), spots.get(place).y());
      }
    }
  }

  private static int effectsDrawnBeside(HandledScreen<?> screen) {
    final PlayerEntity player = MinecraftClient.getInstance().player;
    return screen instanceof AbstractInventoryScreen<?> && player != null
        ? player.getStatusEffects().size()
        : 0;
  }
}
