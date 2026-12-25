package com.grahambartley.totalstorage.listing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.filter.SearchQuery;
import com.grahambartley.totalstorage.filter.TagCombinationMode;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TerminalListingStateTest {
  private final TerminalListingState state = new TerminalListingState();

  @Test
  void aScreenThatHasAskedForNothingIsShowingNothing() {
    assertTrue(state.window().isEmpty());
    assertFalse(state.hasWindow());
    assertSame(ItemFilter.NONE, state.filter());
    assertEquals(ListingRevision.NONE, state.revision());
  }

  @Test
  void whatAScreenAsksForIsRememberedForTheNextAnswer() {
    ItemFilter filter = new ItemFilter(Set.of("wood"), TagCombinationMode.OR, SearchQuery.EMPTY);

    state.requested(ListingWindow.of(72, 72), filter);

    assertEquals(ListingWindow.of(72, 72), state.window());
    assertEquals(filter, state.filter());
    assertTrue(state.hasWindow());
  }

  @Test
  void aLaterRequestReplacesTheOneBeforeItRatherThanAddingToIt() {
    state.requested(ListingWindow.of(0, 72), ItemFilter.ofQuery(SearchQuery.parse("oak")));

    state.requested(ListingWindow.of(144, 72), ItemFilter.NONE);

    assertEquals(ListingWindow.of(144, 72), state.window());
    assertSame(ItemFilter.NONE, state.filter());
  }

  @Test
  void aRequestMissingEitherHalfFallsBackToAskingForNothingInParticular() {
    state.requested(null, null);

    assertEquals(ListingWindow.EMPTY, state.window());
    assertSame(ItemFilter.NONE, state.filter());
  }

  @Test
  void everyAnswerIsStampedNewerThanTheOneBeforeIt() {
    assertEquals(1L, state.nextRevision());
    assertEquals(2L, state.nextRevision());
    assertEquals(2L, state.revision());
  }

  @Test
  void aWindowOfNoRowsIsNotAWindowWorthPushingTo() {
    state.requested(ListingWindow.of(40, 0), ItemFilter.NONE);

    assertFalse(state.hasWindow());
  }
}
