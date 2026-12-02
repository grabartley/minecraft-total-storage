package com.grahambartley.totalstorage.screen;

import java.util.ArrayList;
import java.util.List;

public final class ScreenButtons {
  private ScreenButtons() {}

  public static final int NO_PLACE = -1;

  public static List<Integer> placesOf(List<Boolean> offered) {
    final List<Integer> places = new ArrayList<>(offered.size());
    int next = 0;
    for (final boolean shown : offered) {
      places.add(shown ? next++ : NO_PLACE);
    }
    return List.copyOf(places);
  }

  public static List<ScreenButton> of(boolean playerInventory, boolean sortable) {
    final List<ScreenButton> buttons = new ArrayList<>(ScreenButton.values().length);
    if (playerInventory) {
      buttons.add(ScreenButton.QUICK_STACK);
    }
    if (sortable) {
      buttons.add(ScreenButton.SORT);
    }
    if (!playerInventory) {
      buttons.add(ScreenButton.CONTAINER_SETTINGS);
    }
    return List.copyOf(buttons);
  }
}
