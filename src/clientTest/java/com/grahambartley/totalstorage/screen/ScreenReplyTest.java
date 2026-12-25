package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScreenReplyTest {
  private static final int SYNC_ID = 3;

  private final ScreenReply<String> replies = new ScreenReply<>();

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, SYNC_ID})
  void nothingIsHeldUntilTheServerReplies(int syncId) {
    assertEquals(Optional.empty(), replies.valueFor(syncId));
    assertEquals(Optional.empty(), replies.take(syncId));
  }

  @Test
  void aReplyIsOnlyForTheScreenItNames() {
    replies.accept(SYNC_ID, "reply");

    assertEquals(Optional.of("reply"), replies.valueFor(SYNC_ID));
    assertEquals(Optional.empty(), replies.valueFor(SYNC_ID + 1));
  }

  @Test
  void aLaterReplyReplacesTheOneBefore() {
    replies.accept(SYNC_ID, "first");
    replies.accept(SYNC_ID + 1, "second");

    assertEquals(Optional.empty(), replies.valueFor(SYNC_ID));
    assertEquals(Optional.of("second"), replies.valueFor(SYNC_ID + 1));
  }

  @Test
  void aReplyIsTakenOnce() {
    replies.accept(SYNC_ID, "reply");

    assertEquals(Optional.of("reply"), replies.take(SYNC_ID));
    assertEquals(Optional.empty(), replies.take(SYNC_ID));
  }

  @Test
  void takingForAnotherScreenLeavesTheReplyWhereItIs() {
    replies.accept(SYNC_ID, "reply");

    assertEquals(Optional.empty(), replies.take(SYNC_ID + 1));
    assertEquals(Optional.of("reply"), replies.take(SYNC_ID));
  }

  @Test
  void clearingForgetsTheReply() {
    replies.accept(SYNC_ID, "reply");
    replies.clear();

    assertEquals(Optional.empty(), replies.valueFor(SYNC_ID));
  }
}
