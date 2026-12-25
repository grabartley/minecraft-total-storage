package com.grahambartley.totalstorage.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grahambartley.totalstorage.operation.TerminalNoticeTone;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;

class TerminalNoticePayloadTest {
  private static final int SYNC_ID = 4;

  @Test
  void aNoticeWithoutAHeadlineLeadsWithItsMessage() {
    final Text message = Text.literal("Nothing to sort");

    assertEquals(
        message,
        new TerminalNoticePayload(SYNC_ID, TerminalNoticeTone.PARTIAL, null, message).headline());
  }

  @Test
  void aNoticeMustSaySomethingAndHowItWent() {
    assertThrows(
        NullPointerException.class,
        () -> new TerminalNoticePayload(SYNC_ID, TerminalNoticeTone.FAILED, null, null));
    assertThrows(
        NullPointerException.class,
        () -> new TerminalNoticePayload(SYNC_ID, null, null, Text.literal("Sorted")));
  }
}
