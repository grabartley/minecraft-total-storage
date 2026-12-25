package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingRevision;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ScreenMirrorTest {
  private static final int SYNC_ID = 7;
  private static final int OTHER_SYNC_ID = 8;
  private static final String PENDING = "pending";

  private final ScreenMirror<String> mirror = new ScreenMirror<>(PENDING);

  @AfterEach
  void closeTheListing() {
    ScreenMirror.LISTING.closed();
  }

  @Test
  void aScreenThatHasNotBeenAnsweredShowsThePendingValue() {
    mirror.opened(SYNC_ID);

    assertTrue(mirror.isShowing(SYNC_ID));
    assertEquals(PENDING, mirror.value());
  }

  @Test
  void everyAnswerForTheOpenScreenReplacesTheLast() {
    mirror.opened(SYNC_ID);

    assertTrue(mirror.accept(SYNC_ID, "first"));
    assertTrue(mirror.accept(SYNC_ID, "second"));
    assertEquals("second", mirror.value());
  }

  @Test
  void anAnswerForAnotherScreenIsDropped() {
    mirror.opened(SYNC_ID);

    assertFalse(mirror.accept(OTHER_SYNC_ID, "answer"));
    assertFalse(mirror.isShowing(OTHER_SYNC_ID));
    assertEquals(PENDING, mirror.value());
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 0, SYNC_ID})
  void nothingIsKeptWhileNoScreenIsOpen(int syncId) {
    assertFalse(mirror.accept(syncId, "answer"));
    assertFalse(mirror.isShowing(syncId));
    assertEquals(PENDING, mirror.value());
  }

  @Test
  void anAnswerWithNothingInItLeavesTheLastOneShowing() {
    mirror.opened(SYNC_ID);
    mirror.accept(SYNC_ID, "answer");

    assertFalse(mirror.accept(SYNC_ID, null));
    assertEquals("answer", mirror.value());
  }

  @Test
  void openingAScreenForgetsWhateverTheLastOneWasShowing() {
    mirror.opened(SYNC_ID);
    mirror.accept(SYNC_ID, "answer");

    mirror.opened(OTHER_SYNC_ID);

    assertEquals(PENDING, mirror.value());
    assertFalse(mirror.accept(SYNC_ID, "late"));
    assertTrue(mirror.accept(OTHER_SYNC_ID, "answer"));
  }

  @Test
  void closingForgetsTheScreenAndWhatItHeld() {
    mirror.opened(SYNC_ID);
    mirror.accept(SYNC_ID, "answer");

    mirror.closed();

    assertFalse(mirror.isShowing(SYNC_ID));
    assertEquals(PENDING, mirror.value());
    assertFalse(mirror.accept(SYNC_ID, "late"));
  }

  @ParameterizedTest(name = "revision {0} arriving after revision 5")
  @ValueSource(longs = {1L, 4L, 5L})
  void aListingPageNoNewerThanTheOneShowingIsDropped(long arriving) {
    ScreenMirror.LISTING.opened(SYNC_ID);
    ScreenMirror.LISTING.accept(SYNC_ID, ListingPage.pending(5L));

    assertFalse(ScreenMirror.LISTING.accept(SYNC_ID, ListingPage.pending(arriving)));
    assertEquals(5L, ScreenMirror.LISTING.value().revision());
    assertTrue(ScreenMirror.LISTING.accept(SYNC_ID, ListingPage.pending(6L)));
  }

  @Test
  void aNewListingScreenTakesPagesFromTheFirstRevisionAgain() {
    ScreenMirror.LISTING.opened(SYNC_ID);
    ScreenMirror.LISTING.accept(SYNC_ID, ListingPage.pending(9L));

    ScreenMirror.LISTING.opened(OTHER_SYNC_ID);

    assertEquals(ListingRevision.NONE, ScreenMirror.LISTING.value().revision());
    assertTrue(ScreenMirror.LISTING.accept(OTHER_SYNC_ID, ListingPage.pending(1L)));
  }
}
