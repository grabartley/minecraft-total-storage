package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingRevision;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import java.util.Objects;
import java.util.function.BiPredicate;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;

public final class ScreenMirror<T> {
  public static final ScreenMirror<NetworkSettingsView> SETTINGS =
      new ScreenMirror<>(NetworkSettingsView.pending());
  public static final ScreenMirror<NetworkTagView> TAGS =
      new ScreenMirror<>(NetworkTagView.pending());
  public static final ScreenMirror<ListingPage<ItemVariant>> LISTING =
      new ScreenMirror<>(
          ListingPage.pending(ListingRevision.NONE),
          (arriving, shown) -> ListingRevision.supersedes(arriving.revision(), shown.revision()));

  private static final int NO_SCREEN = -1;

  private final T pending;
  private final BiPredicate<T, T> replaces;
  private T value;
  private int openSyncId = NO_SCREEN;

  public ScreenMirror(T pending) {
    this(pending, (arriving, shown) -> true);
  }

  public ScreenMirror(T pending, BiPredicate<T, T> replaces) {
    this.pending = Objects.requireNonNull(pending, "pending");
    this.replaces = Objects.requireNonNull(replaces, "replaces");
    value = pending;
  }

  public void opened(int syncId) {
    openSyncId = syncId;
    value = pending;
  }

  public boolean accept(int syncId, T arriving) {
    if (arriving == null || !isShowing(syncId) || !replaces.test(arriving, value)) {
      return false;
    }
    value = arriving;
    return true;
  }

  public T value() {
    return value;
  }

  public boolean isShowing(int syncId) {
    return openSyncId != NO_SCREEN && openSyncId == syncId;
  }

  public void closed() {
    opened(NO_SCREEN);
  }
}
