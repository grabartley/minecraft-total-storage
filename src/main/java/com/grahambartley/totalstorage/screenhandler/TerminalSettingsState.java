package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.listing.ListingWindow;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;

public final class TerminalSettingsState {
  private ListingWindow window = ListingWindow.EMPTY;
  private final Optional<BlockPos> focus;
  private boolean showing;

  public TerminalSettingsState() {
    this(Optional.empty());
  }

  private TerminalSettingsState(Optional<BlockPos> focus) {
    this.focus = focus;
  }

  public static TerminalSettingsState focusedOn(BlockPos container) {
    return new TerminalSettingsState(Optional.of(container.toImmutable()));
  }

  public Optional<BlockPos> focus() {
    return focus;
  }

  public void showing(ListingWindow requested) {
    showing = true;
    window = requested == null ? ListingWindow.EMPTY : requested;
  }

  public ListingWindow window() {
    return window;
  }

  public boolean isOpen() {
    return showing;
  }

  @Override
  public String toString() {
    return "TerminalSettingsState[showing=" + showing + ", window=" + window + "]";
  }
}
