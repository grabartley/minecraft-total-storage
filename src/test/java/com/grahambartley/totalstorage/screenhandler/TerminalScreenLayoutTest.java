package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.listing.ListingWindow;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalScreenLayoutTest {
  private static final int VANILLA_SLOT = 18;
  private static final int VANILLA_SLOT_BORDER = 1;
  private static final int LINE_OF_TEXT = 9;
  private static final int SMALLEST_SCREEN_WIDTH = 320;
  private static final int SMALLEST_SCREEN_HEIGHT = 240;

  private record Area(String name, int x, int y, int width, int height) {
    int right() {
      return x + width;
    }

    int bottom() {
      return y + height;
    }

    boolean touches(Area other) {
      return x <= other.right() && other.x <= right() && y <= other.bottom() && other.y <= bottom();
    }

    boolean holds(Area inner) {
      return inner.x >= x && inner.y >= y && inner.right() <= right() && inner.bottom() <= bottom();
    }

    @Override
    public String toString() {
      return name;
    }
  }

  private static final Area FRAMED =
      new Area(
          "the space inside the frame",
          TerminalScreenLayout.EDGE,
          TerminalScreenLayout.TITLE_Y,
          TerminalScreenLayout.WINDOW_WIDTH - 2 * TerminalScreenLayout.EDGE,
          TerminalScreenLayout.WINDOW_HEIGHT
              - TerminalScreenLayout.EDGE
              - TerminalScreenLayout.TITLE_Y);

  private static final Area SEARCH =
      new Area(
          "search box",
          TerminalScreenLayout.SEARCH_X,
          TerminalScreenLayout.SEARCH_Y,
          TerminalScreenLayout.SEARCH_WIDTH,
          TerminalScreenLayout.SEARCH_HEIGHT);

  private static final Area SEARCH_ICON =
      new Area(
          "search icon",
          TerminalScreenLayout.SEARCH_ICON_X,
          TerminalScreenLayout.SEARCH_ICON_Y,
          TerminalScreenLayout.SEARCH_ICON_SIZE,
          TerminalScreenLayout.SEARCH_ICON_SIZE);

  private static final Area SEARCH_TEXT =
      new Area(
          "search text",
          TerminalScreenLayout.SEARCH_TEXT_X,
          TerminalScreenLayout.SEARCH_TEXT_Y,
          TerminalScreenLayout.SEARCH_TEXT_WIDTH,
          TerminalScreenLayout.SEARCH_TEXT_HEIGHT);

  static List<Area> parts() {
    return List.of(
        new Area(
            "title",
            TerminalScreenLayout.TITLE_X,
            TerminalScreenLayout.TITLE_Y,
            FRAMED.right() - TerminalScreenLayout.TITLE_X,
            LINE_OF_TEXT),
        new Area(
            "side column",
            TerminalScreenLayout.SIDE_X,
            TerminalScreenLayout.HEADER_Y,
            TerminalScreenLayout.SIDE_WIDTH,
            TerminalScreenLayout.BOTTOM_Y - TerminalScreenLayout.HEADER_Y),
        SEARCH,
        new Area(
            "fuzzy search toggle",
            TerminalScreenLayout.FUZZY_X,
            TerminalScreenLayout.FUZZY_Y,
            TerminalScreenLayout.FUZZY_SIZE,
            TerminalScreenLayout.FUZZY_SIZE),
        new Area(
            "listing",
            TerminalScreenLayout.GRID_X,
            TerminalScreenLayout.GRID_Y,
            TerminalScreenLayout.GRID_WIDTH,
            TerminalScreenLayout.GRID_HEIGHT),
        new Area(
            "scrollbar",
            TerminalScreenLayout.SCROLLBAR_X,
            TerminalScreenLayout.SCROLLBAR_Y,
            TerminalScreenLayout.SCROLLBAR_WIDTH,
            TerminalScreenLayout.SCROLLBAR_HEIGHT),
        new Area(
            "status line",
            TerminalScreenLayout.STATUS_X,
            TerminalScreenLayout.STATUS_Y,
            TerminalScreenLayout.STATUS_WIDTH,
            TerminalScreenLayout.STATUS_HEIGHT),
        slots("main inventory", 0, 26),
        slots("hotbar", 27, 35));
  }

  private static Area slots(String name, int first, int last) {
    final int x = TerminalScreenLayout.x(first) - VANILLA_SLOT_BORDER;
    final int y = TerminalScreenLayout.y(first) - VANILLA_SLOT_BORDER;
    return new Area(
        name,
        x,
        y,
        TerminalScreenLayout.x(last) - VANILLA_SLOT_BORDER + VANILLA_SLOT - x,
        TerminalScreenLayout.y(last) - VANILLA_SLOT_BORDER + VANILLA_SLOT - y);
  }

  static List<Arguments> neighbours() {
    final List<Area> parts = parts();
    final List<Arguments> pairs = new ArrayList<>();
    for (int first = 0; first < parts.size(); first++) {
      for (int second = first + 1; second < parts.size(); second++) {
        pairs.add(Arguments.of(parts.get(first), parts.get(second)));
      }
    }
    return pairs;
  }

  static Stream<Integer> everyCell() {
    return IntStream.range(0, TerminalScreenLayout.LISTING_PAGE_SIZE).boxed();
  }

  @DisplayName("no two parts of the window overlap or touch")
  @ParameterizedTest(name = "{0} and {1}")
  @MethodSource("neighbours")
  void noTwoPartsOfTheWindowTouch(Area first, Area second) {
    assertFalse(first.touches(second), first + " touches " + second);
  }

  @ParameterizedTest
  @MethodSource("parts")
  void everyPartClearsTheFrameOfTheWindow(Area part) {
    assertTrue(FRAMED.holds(part), part + " runs under the frame");
  }

  @Test
  void theSearchIconAndTextSitInsideTheSearchBoxWithoutTouching() {
    assertTrue(SEARCH.holds(SEARCH_ICON));
    assertTrue(SEARCH.holds(SEARCH_TEXT));
    assertFalse(SEARCH_ICON.touches(SEARCH_TEXT));
  }

  @Test
  void theWindowFitsTheSmallestScreenVanillaWillDrawItAt() {
    assertTrue(TerminalScreenLayout.WINDOW_WIDTH <= SMALLEST_SCREEN_WIDTH);
    assertTrue(TerminalScreenLayout.WINDOW_HEIGHT <= SMALLEST_SCREEN_HEIGHT);
  }

  @DisplayName("each handler slot stands for an inventory slot and is drawn in its own place")
  @ParameterizedTest(name = "slot {0} is inventory slot {1} at ({2}, {3})")
  @CsvSource({
    "0, 9, 96, 140, false",
    "8, 17, 240, 140, false",
    "9, 18, 96, 158, false",
    "26, 35, 240, 176, false",
    "27, 0, 96, 198, true",
    "35, 8, 240, 198, true"
  })
  void aHandlerSlotStandsForAnInventorySlotDrawnInItsPlace(
      int handlerIndex, int inventorySlot, int x, int y, boolean hotbar) {
    assertEquals(inventorySlot, TerminalScreenLayout.inventoryIndex(handlerIndex));
    assertEquals(x, TerminalScreenLayout.x(handlerIndex));
    assertEquals(y, TerminalScreenLayout.y(handlerIndex));
    assertEquals(hotbar, TerminalScreenLayout.isHotbar(handlerIndex));
  }

  @Test
  void everyInventorySlotIsOfferedOnceInAPlaceOfItsOwn() {
    final List<Integer> slots =
        IntStream.range(0, TerminalScreenLayout.SLOT_COUNT).boxed().toList();

    assertEquals(
        IntStream.range(0, 36).boxed().collect(Collectors.toSet()),
        slots.stream().map(TerminalScreenLayout::inventoryIndex).collect(Collectors.toSet()));
    assertEquals(
        36,
        slots.stream()
            .map(slot -> List.of(TerminalScreenLayout.x(slot), TerminalScreenLayout.y(slot)))
            .distinct()
            .count());
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 36, 100})
  void anIndexThatIsNotASlotIsRefusedRatherThanGuessedAt(int handlerIndex) {
    assertThrows(
        IndexOutOfBoundsException.class, () -> TerminalScreenLayout.inventoryIndex(handlerIndex));
    assertThrows(IndexOutOfBoundsException.class, () -> TerminalScreenLayout.x(handlerIndex));
    assertThrows(IndexOutOfBoundsException.class, () -> TerminalScreenLayout.y(handlerIndex));
  }

  @ParameterizedTest
  @ValueSource(ints = {-1, 45, 1000})
  void anIndexThatIsNotACellIsRefused(int cell) {
    assertThrows(IndexOutOfBoundsException.class, () -> TerminalScreenLayout.cellX(cell));
    assertThrows(IndexOutOfBoundsException.class, () -> TerminalScreenLayout.cellY(cell));
  }

  @ParameterizedTest
  @MethodSource("everyCell")
  void everyCellIsFoundAtItsOwnCornersAndIsPartOfTheListing(int cell) {
    final int left = TerminalScreenLayout.cellX(cell);
    final int top = TerminalScreenLayout.cellY(cell);
    final int right = left + VANILLA_SLOT - 1;
    final int bottom = top + VANILLA_SLOT - 1;

    assertEquals(cell, TerminalScreenLayout.cellAt(left, top));
    assertEquals(cell, TerminalScreenLayout.cellAt(right, top));
    assertEquals(cell, TerminalScreenLayout.cellAt(left, bottom));
    assertEquals(cell, TerminalScreenLayout.cellAt(right, bottom));
    assertTrue(TerminalScreenLayout.isOverListing(left, top));
    assertTrue(TerminalScreenLayout.isOverListing(right, bottom));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8})
  void aColumnOfTheListingSitsAboveTheSameColumnOfTheInventory(int column) {
    assertEquals(
        TerminalScreenLayout.x(column),
        TerminalScreenLayout.cellX(column) + TerminalScreenLayout.SLOT_ITEM_OFFSET);
  }

  @Test
  void aFullListingFitsInTheMostAPageMayCarry() {
    assertTrue(TerminalScreenLayout.LISTING_PAGE_SIZE <= ListingWindow.MAX_LENGTH);
  }

  @DisplayName("a point in the window is over the part drawn there and no other")
  @ParameterizedTest(name = "({0}, {1})")
  @CsvSource({
    "95,  33,  0,  true,  false, false, false",
    "256, 122, 44, true,  false, false, false",
    "94,  33,  -1, false, false, false, false",
    "95,  32,  -1, false, false, false, false",
    "95,  123, -1, false, false, false, false",
    "257, 33,  -1, true,  false, false, false",
    "258, 122, -1, true,  false, false, false",
    "259, 33,  -1, true,  true,  false, false",
    "270, 122, -1, true,  true,  false, false",
    "271, 33,  -1, false, false, false, false",
    "259, 32,  -1, false, false, false, false",
    "259, 123, -1, false, false, false, false",
    "95,  17,  -1, false, false, true,  false",
    "254, 30,  -1, false, false, true,  false",
    "94,  17,  -1, false, false, false, false",
    "95,  16,  -1, false, false, false, false",
    "255, 17,  -1, false, false, false, false",
    "257, 17,  -1, false, false, false, false",
    "95,  31,  -1, false, false, false, false",
    "95,  127, -1, false, false, false, true",
    "270, 136, -1, false, false, false, true",
    "95,  126, -1, false, false, false, false",
    "94,  128, -1, false, false, false, false",
    "271, 128, -1, false, false, false, false",
    "95,  137, -1, false, false, false, false",
    "0,   0,   -1, false, false, false, false"
  })
  void aPointIsOverThePartDrawnThereAndNoOther(
      int x, int y, int cell, boolean listing, boolean scrollbar, boolean search, boolean status) {
    assertEquals(cell, TerminalScreenLayout.cellAt(x, y), "cell");
    assertEquals(listing, TerminalScreenLayout.isOverListing(x, y), "listing");
    assertEquals(scrollbar, TerminalScreenLayout.isOverScrollbar(x, y), "scrollbar");
    assertEquals(search, TerminalScreenLayout.isOverSearch(x, y), "search box");
    assertEquals(status, TerminalScreenLayout.isOverStatus(x, y), "status line");
  }
}
