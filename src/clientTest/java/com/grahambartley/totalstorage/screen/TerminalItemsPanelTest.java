package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingStatus;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.screenhandler.TerminalScreenLayout;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalItemsPanelTest {

  private static ListingPage<ItemVariant> live(int totalMatching) {
    return new ListingPage<>(1L, ListingStatus.LIVE, 0, totalMatching, List.of());
  }

  private static TerminalItemsPanel showing(ListingPage<ItemVariant> page) {
    TerminalItemsPanel panel = new TerminalItemsPanel();
    panel.beginFrame(page);
    return panel;
  }

  static Stream<Arguments> pagesWithNoRows() {
    return Stream.of(
        Arguments.of("before the server answers", ListingPage.<ItemVariant>pending(0L)),
        Arguments.of("while the network is offline", ListingPage.<ItemVariant>offline(1L)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("pagesWithNoRows")
  void aPageWithNoRowsHasNoCellUnderThePointer(String when, ListingPage<ItemVariant> page) {
    assertEquals(
        TerminalScreenLayout.NO_CELL,
        showing(page)
            .hoveredCell(TerminalScreenLayout.cellX(4) + 1, TerminalScreenLayout.cellY(4) + 1));
  }

  @Test
  void aPointerBesideTheGridHasNoCellUnderIt() {
    TerminalItemsPanel panel = showing(live(500));

    assertEquals(
        TerminalScreenLayout.NO_CELL,
        panel.hoveredCell(TerminalScreenLayout.GRID_X - 1, TerminalScreenLayout.GRID_Y));
    assertEquals(
        TerminalScreenLayout.NO_CELL,
        panel.hoveredCell(TerminalScreenLayout.GRID_X, TerminalScreenLayout.GRID_Y - 1));
  }

  @Test
  void anEmptyCellOfALivePageIsStillUnderThePointer() {
    TerminalItemsPanel panel = showing(live(1));
    int lastCell = TerminalScreenLayout.LISTING_PAGE_SIZE - 1;

    assertNull(panel.rowAt(lastCell), "this test needs a cell with no item in it");
    assertEquals(
        lastCell,
        panel.hoveredCell(
            TerminalScreenLayout.cellX(lastCell) + 1, TerminalScreenLayout.cellY(lastCell) + 1),
        "a cell with no item in it still highlights, the way a vanilla slot does");
  }

  @Test
  void aCellOfAPageWithNoRowsHoldsNothing() {
    TerminalItemsPanel panel = showing(ListingPage.pending(0L));

    assertNull(panel.rowAt(0));
    assertNull(panel.rowAt(TerminalScreenLayout.LISTING_PAGE_SIZE - 1));
  }

  @ParameterizedTest(name = "scrolled to row {0}")
  @CsvSource({"0, 0, 81", "10, 54, 117", "50, 414, 117"})
  void theRowsAskedForFollowTheScrollWithABufferEitherSide(
      int topRow, int expectedOffset, int expectedLength) {
    TerminalItemsPanel panel = showing(live(1000));
    panel.scroll().scrollTo(topRow);

    assertEquals(ListingWindow.of(expectedOffset, expectedLength), panel.prefetch().window());
  }

  @Test
  void theScrollIsBroughtBackInsideAListingThatShrank() {
    TerminalItemsPanel panel = new TerminalItemsPanel();
    panel.beginFrame(new ListingPage<>(1L, ListingStatus.LIVE, 0, 500, List.of()));
    panel.scroll().scrollBy(4);
    assertTrue(panel.scroll().firstIndex() > 0);

    panel.beginFrame(ListingPage.offline(2L));

    assertEquals(0, panel.scroll().firstIndex());
  }

  @Test
  void grabbingTheScrollerAtTheBottomOfItsTrackScrollsToTheEnd() {
    TerminalItemsPanel panel = showing(live(500));

    assertTrue(
        panel.grabScrollbar(
            TerminalScreenLayout.SCROLLBAR_Y + TerminalScreenLayout.SCROLLBAR_HEIGHT - 2));

    assertEquals(panel.scroll().maxTopRow(), panel.scroll().topRow());
  }

  @Test
  void theScrollerCannotBeGrabbedWhenEverythingFits() {
    TerminalItemsPanel panel = showing(live(TerminalScreenLayout.LISTING_PAGE_SIZE));

    assertFalse(panel.grabScrollbar(TerminalScreenLayout.SCROLLBAR_Y + 10));
  }

  @ParameterizedTest(name = "{0} kinds of item")
  @ValueSource(ints = {100, 500, 5000})
  void theScrollerStaysTheSizeOfVanillasHoweverLongTheListingIs(int totalMatching) {
    assertEquals(15, showing(live(totalMatching)).scrollbar().thumbHeight());
  }
}
