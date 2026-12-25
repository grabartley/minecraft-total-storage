package com.grahambartley.totalstorage.screen;

import java.util.Objects;

public final class TerminalScrollbar {
  private static final int MIN_THUMB_HEIGHT = 6;

  private final ListingScroll scroll;
  private final int trackHeight;
  private final int fixedThumbHeight;

  private boolean dragging;
  private int grabOffset;

  public TerminalScrollbar(ListingScroll scroll, int trackHeight) {
    this(scroll, trackHeight, 0);
  }

  public TerminalScrollbar(ListingScroll scroll, int trackHeight, int fixedThumbHeight) {
    this.scroll = Objects.requireNonNull(scroll, "scroll");
    if (trackHeight <= 0) {
      throw new IllegalArgumentException("a track needs a height: " + trackHeight);
    }
    if (fixedThumbHeight < 0 || fixedThumbHeight > trackHeight) {
      throw new IllegalArgumentException(
          "a thumb of " + fixedThumbHeight + " does not fit a track of " + trackHeight);
    }
    this.trackHeight = trackHeight;
    this.fixedThumbHeight = fixedThumbHeight;
  }

  public boolean isEnabled() {
    return scroll.overflows();
  }

  public boolean isDragging() {
    return dragging;
  }

  public int thumbHeight() {
    if (fixedThumbHeight > 0) {
      return fixedThumbHeight;
    }
    return thumbHeight(trackHeight, scroll.visibleRows(), scroll.totalRows());
  }

  public int thumbTop() {
    return thumbTop(trackHeight, thumbHeight(), scroll.topRow(), scroll.maxTopRow());
  }

  public boolean grab(int offsetInTrack) {
    if (!isEnabled()) {
      return false;
    }
    dragging = true;
    final int height = thumbHeight();
    final int top = thumbTop();
    if (offsetInTrack >= top && offsetInTrack < top + height) {
      grabOffset = offsetInTrack - top;
      return true;
    }
    grabOffset = height / 2;
    dragTo(offsetInTrack);
    return true;
  }

  public void dragTo(int offsetInTrack) {
    scroll.scrollTo(
        rowAt(trackHeight, thumbHeight(), offsetInTrack - grabOffset, scroll.maxTopRow()));
  }

  public void release() {
    dragging = false;
  }

  private static int thumbHeight(int trackHeight, int visibleRows, int totalRows) {
    if (totalRows <= visibleRows) {
      return trackHeight;
    }
    final int proportional = trackHeight * visibleRows / totalRows;
    return Math.max(MIN_THUMB_HEIGHT, Math.min(trackHeight, proportional));
  }

  private static int thumbTop(int trackHeight, int thumbHeight, int topRow, int maxTopRow) {
    if (maxTopRow <= 0) {
      return 0;
    }
    final long travel = Math.max(0, trackHeight - thumbHeight);
    final long row = Math.max(0, Math.min(maxTopRow, topRow));
    return (int) ((row * travel + maxTopRow / 2) / maxTopRow);
  }

  private static int rowAt(int trackHeight, int thumbHeight, int thumbTop, int maxTopRow) {
    final long travel = Math.max(0, trackHeight - thumbHeight);
    if (maxTopRow <= 0 || travel == 0L) {
      return 0;
    }
    final long clamped = Math.max(0L, Math.min(travel, thumbTop));
    return (int) ((clamped * maxTopRow + travel / 2L) / travel);
  }
}
