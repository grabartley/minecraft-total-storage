package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalScrollbarTest {
  private static final int COLUMNS = 9;
  private static final int VISIBLE_ROWS = 5;
  private static final int TRACK = 100;

  private final ListingScroll scroll = new ListingScroll(COLUMNS, VISIBLE_ROWS);
  private final TerminalScrollbar scrollbar = new TerminalScrollbar(scroll, TRACK);

  private void aLongListing() {
    scroll.fit(50 * COLUMNS);
  }

  @Test
  void aListingThatFitsOnScreenHasNothingToGrab() {
    scroll.fit(VISIBLE_ROWS * COLUMNS);

    assertFalse(scrollbar.isEnabled());
    assertFalse(scrollbar.grab(0));
    assertFalse(scrollbar.isDragging());
  }

  @Test
  void aListingThatFitsOnScreenFillsItsTrack() {
    scroll.fit(VISIBLE_ROWS * COLUMNS);

    assertEquals(TRACK, scrollbar.thumbHeight());
    assertEquals(0, scrollbar.thumbTop());
  }

  @ParameterizedTest(name = "{0} rows: {1}")
  @CsvSource({"5, false", "6, true"})
  void onlyAListingLongerThanTheScreenCanBeScrolled(int rows, boolean enabled) {
    scroll.fit(rows * COLUMNS);

    assertEquals(enabled, scrollbar.isEnabled());
  }

  @Test
  void grabbingTheThumbWithoutMovingItLeavesTheGridWhereItWas() {
    aLongListing();
    scroll.scrollTo(20);
    int top = scrollbar.thumbTop();

    scrollbar.grab(top + 1);

    assertTrue(scrollbar.isDragging());
    assertEquals(20, scroll.topRow());
  }

  @Test
  void clickingTheTrackBesideTheThumbJumpsItUnderThePointer() {
    aLongListing();

    scrollbar.grab(TRACK - 1);

    assertTrue(scrollbar.isDragging());
    assertEquals(scroll.maxTopRow(), scroll.topRow());
  }

  @Test
  void aDragKeepsItsHoldOnTheThumbUntilItIsReleased() {
    aLongListing();
    scrollbar.grab(0);

    assertTrue(scrollbar.isDragging());

    scrollbar.release();

    assertFalse(scrollbar.isDragging());
  }

  @Test
  void aDragPastEitherEndOfTheTrackStopsAtThatEnd() {
    aLongListing();
    scrollbar.grab(0);

    scrollbar.dragTo(-500);
    assertEquals(0, scroll.topRow());

    scrollbar.dragTo(10_000);
    assertEquals(scroll.maxTopRow(), scroll.topRow());
  }

  @Test
  void aScrollbarWithNothingToScrollIsRefused() {
    assertThrows(NullPointerException.class, () -> new TerminalScrollbar(null, TRACK));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, -100})
  void aTrackWithNoHeightIsRefused(int trackHeight) {
    assertThrows(IllegalArgumentException.class, () -> new TerminalScrollbar(scroll, trackHeight));
  }

  @ParameterizedTest(name = "{0} rows")
  @ValueSource(ints = {6, 50, 500})
  void aThumbGivenItsOwnHeightKeepsItHoweverLongTheListingIs(int rows) {
    scroll.fit(rows * COLUMNS);

    assertEquals(15, new TerminalScrollbar(scroll, TRACK, 15).thumbHeight());
  }

  @ParameterizedTest(name = "{0} rows of {1} visible fills {2} of the track")
  @CsvSource({"10, 5, 50", "20, 5, 25", "50, 5, 10", "100000, 1, 6"})
  void theThumbMeasuresTheShareOfTheListingOnScreenAndStaysBigEnoughToGrab(
      int totalRows, int visibleRows, int expected) {
    final ListingScroll listing = new ListingScroll(1, visibleRows);
    listing.fit(totalRows);

    assertEquals(expected, new TerminalScrollbar(listing, TRACK).thumbHeight());
  }

  @ParameterizedTest(name = "a listing of {0} rows")
  @ValueSource(ints = {6, 50, 5_005, Integer.MAX_VALUE})
  void theThumbTravelsFromTheTopOfTheTrackToTheBottomAndBackHoweverLongTheListing(int totalRows) {
    final ListingScroll listing = new ListingScroll(1, VISIBLE_ROWS);
    final TerminalScrollbar bar = new TerminalScrollbar(listing, TRACK);
    listing.fit(totalRows);

    assertEquals(0, bar.thumbTop());
    bar.grab(0);
    bar.dragTo(TRACK - bar.thumbHeight());
    assertEquals(listing.maxTopRow(), listing.topRow());
    assertEquals(TRACK - bar.thumbHeight(), bar.thumbTop());
    bar.dragTo(0);
    assertEquals(0, listing.topRow());
  }

  static IntStream everyRowOfALongListing() {
    return IntStream.rangeClosed(0, 51);
  }

  @ParameterizedTest(name = "row {0}")
  @MethodSource("everyRowOfALongListing")
  void draggingTheThumbToWhereARowPutItLandsBackOnThatRow(int row) {
    scroll.fit(56 * COLUMNS);
    scroll.scrollTo(row);
    final int top = scrollbar.thumbTop();
    scrollbar.grab(top);
    scrollbar.dragTo(0);

    scrollbar.dragTo(top);

    assertEquals(row, scroll.topRow());
  }

  @Test
  void aListingWithMoreRowsThanPixelsStaysNearWhereTheThumbIsDrawn() {
    scroll.fit(5_005 * COLUMNS);
    final int rowsPerPixel = scroll.maxTopRow() / (TRACK - scrollbar.thumbHeight());
    for (int row = 0; row <= scroll.maxTopRow(); row += 97) {
      scroll.scrollTo(row);
      final int top = scrollbar.thumbTop();
      scrollbar.grab(top);
      scrollbar.dragTo(top);

      assertTrue(
          Math.abs(scroll.topRow() - row) <= rowsPerPixel,
          "row " + row + " came back as " + scroll.topRow());
    }
  }

  @Test
  void aThumbAsTallAsItsTrackHasNowhereToGo() {
    aLongListing();
    final TerminalScrollbar full = new TerminalScrollbar(scroll, TRACK, TRACK);
    full.grab(0);
    full.dragTo(40);

    assertEquals(0, full.thumbTop());
    assertEquals(0, scroll.topRow());
  }
}
