package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.config.ScreenButtonAnchor;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public final class ScreenButtonLayout {
  public static final int SIZE = 14;
  public static final int GAP = 2;
  private static final int BAND_INSET_X = 8;
  private static final int BAND_INSET_Y = 3;

  private static final int STEP = SIZE + GAP;
  public static final int NO_PLACE = -1;
  private static final int SLOT_SIZE = 18;

  public record Spot(int x, int y) {}

  private final ScreenButtonAnchor anchor;
  private final int count;
  private boolean clearOfTheEffects;

  public ScreenButtonLayout(ScreenButtonAnchor anchor, int count) {
    this.anchor = anchor;
    this.count = count;
  }

  public List<Spot> spots(ScreenPanel panel, int screenWidth, int screenHeight, int effects) {
    final List<Spot> anchored =
        IntStream.range(0, count).mapToObj(index -> at(anchor, panel, index, count)).toList();
    if (!clearOfTheEffects) {
      clearOfTheEffects =
          StatusEffectColumn.of(panel, screenWidth, effects)
              .filter(column -> anchored.stream().anyMatch(column::covers))
              .isPresent();
    }
    if (!clearOfTheEffects) {
      return anchored;
    }
    return IntStream.range(0, count)
        .mapToObj(index -> beneath(panel, index, count, screenHeight))
        .toList();
  }

  public static List<Integer> placesOf(List<Boolean> offered) {
    final List<Integer> places = new ArrayList<>(offered.size());
    int next = 0;
    for (final boolean shown : offered) {
      places.add(shown ? next++ : NO_PLACE);
    }
    return List.copyOf(places);
  }

  public static boolean isBandClear(ScreenPanel panel, List<Spot> slots) {
    final Spot band = at(ScreenButtonAnchor.INSIDE_TOP_RIGHT, panel, 0, 1);
    return slots.stream().noneMatch(slot -> overlaps(band, slot));
  }

  private static Spot at(ScreenButtonAnchor anchor, ScreenPanel panel, int index, int count) {
    return switch (anchor) {
      case INSIDE_TOP_RIGHT ->
          count == 1 ? inTheBand(panel) : downTheSide(panel, Math.max(0, index));
      case OUTSIDE_TOP_RIGHT -> downTheSide(panel, index);
      case OUTSIDE_BOTTOM_RIGHT -> upTheSide(panel, index);
    };
  }

  private static Spot beneath(ScreenPanel panel, int index, int count, int screenHeight) {
    final int below = panel.y() + panel.height() + GAP;
    return new Spot(
        panel.x() + panel.width() + GAP - (count - index) * STEP,
        below + SIZE <= screenHeight ? below : panel.y() - GAP - SIZE);
  }

  private static Spot inTheBand(ScreenPanel panel) {
    return new Spot(panel.x() + panel.width() - BAND_INSET_X - SIZE, panel.y() + BAND_INSET_Y);
  }

  private static Spot downTheSide(ScreenPanel panel, int place) {
    return new Spot(panel.x() + panel.width() + GAP, panel.y() + BAND_INSET_Y + place * STEP);
  }

  private static Spot upTheSide(ScreenPanel panel, int place) {
    return new Spot(
        panel.x() + panel.width() + GAP,
        panel.y() + panel.height() - BAND_INSET_Y - SIZE - place * STEP);
  }

  private static boolean overlaps(Spot band, Spot slot) {
    return band.x() < slot.x() + SLOT_SIZE
        && slot.x() < band.x() + SIZE
        && band.y() < slot.y() + SLOT_SIZE
        && slot.y() < band.y() + SIZE;
  }
}
