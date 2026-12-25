package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.network.ContainerSettingsOfferPayload;
import com.grahambartley.totalstorage.network.TagSourcesPayload;
import com.grahambartley.totalstorage.network.TerminalTrustReplyPayload;
import java.util.Optional;

public final class ScreenReply<T> {
  public static final ScreenReply<ContainerSettingsOfferPayload> CONTAINER_SETTINGS =
      new ScreenReply<>();
  public static final ScreenReply<TagSourcesPayload> TAG_SOURCES = new ScreenReply<>();
  public static final ScreenReply<TerminalTrustReplyPayload> TRUST = new ScreenReply<>();

  private int repliedSyncId;
  private T latest;

  public void accept(int syncId, T reply) {
    repliedSyncId = syncId;
    latest = reply;
  }

  public Optional<T> valueFor(int syncId) {
    return syncId == repliedSyncId ? Optional.ofNullable(latest) : Optional.empty();
  }

  public Optional<T> take(int syncId) {
    final Optional<T> taken = valueFor(syncId);
    if (taken.isPresent()) {
      clear();
    }
    return taken;
  }

  public void clear() {
    latest = null;
  }
}
