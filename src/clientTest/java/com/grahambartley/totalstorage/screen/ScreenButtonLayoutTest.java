package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.config.ScreenButtonAnchor;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class ScreenButtonLayoutTest {
  private static final ScreenPanel INVENTORY = new ScreenPanel(392, 187, 176, 166);
  private static final int WIDTH = 960;
  private static final int HEIGHT = 540;
  private static final ScreenPanel CHEST = new ScreenPanel(120, 40, 176, 168);
  private static final int FIRST_SLOT_ROW = 17;

  private static List<ScreenButtonLayout.Spot> anchored(
      ScreenButtonAnchor anchor, ScreenPanel panel, int count) {
    return new ScreenButtonLayout(anchor, count).spots(panel, WIDTH, HEIGHT, 0);
  }

  private static List<ScreenButtonLayout.Spot> beneath(
      ScreenPanel panel, int count, int screenHeight) {
    return new ScreenButtonLayout(ScreenButtonAnchor.OUTSIDE_TOP_RIGHT, count)
        .spots(panel, WIDTH, screenHeight, 1);
  }

  static Stream<Arguments> everyAnchorAndCount() {
    return Arrays.stream(ScreenButtonAnchor.values())
        .flatMap(anchor -> Stream.of(Arguments.of(anchor, 1), Arguments.of(anchor, 2)));
  }

  static Stream<Arguments> everyAnchorCountAndScreen() {
    return everyAnchorAndCount()
        .flatMap(
            pair ->
                Stream.of(
                        new int[] {WIDTH, HEIGHT},
                        new int[] {480, 270},
                        new int[] {427, 240},
                        new int[] {260, 240})
                    .flatMap(
                        screen ->
                            IntStream.rangeClosed(1, 9)
                                .mapToObj(
                                    effects ->
                                        Arguments.of(
                                            pair.get()[0],
                                            pair.get()[1],
                                            screen[0],
                                            screen[1],
                                            effects))));
  }

  @ParameterizedTest
  @MethodSource("everyAnchorCountAndScreen")
  void noButtonEverSitsUnderTheColumnTheLayoutSteersAround(
      ScreenButtonAnchor anchor, int count, int screenWidth, int screenHeight, int effects) {
    final ScreenPanel panel =
        new ScreenPanel((screenWidth - 176) / 2, (screenHeight - 166) / 2, 176, 166);
    final List<ScreenButtonLayout.Spot> spots =
        new ScreenButtonLayout(anchor, count).spots(panel, screenWidth, screenHeight, effects);

    StatusEffectColumn.of(panel, screenWidth, effects)
        .ifPresent(
            column ->
                spots.forEach(
                    spot ->
                        assertFalse(column.covers(spot), anchor + " leaves " + spot + " covered")));
    spots.forEach(
        spot -> {
          assertFalse(spot.y() < 0 || spot.y() + ScreenButtonLayout.SIZE > screenHeight);
          assertFalse(spot.x() < 0 || spot.x() + ScreenButtonLayout.SIZE > screenWidth);
        });
  }

  @ParameterizedTest
  @CsvSource({
    "OUTSIDE_TOP_RIGHT, 1, 1, true",
    "OUTSIDE_TOP_RIGHT, 2, 1, true",
    "INSIDE_TOP_RIGHT, 2, 1, true",
    "OUTSIDE_BOTTOM_RIGHT, 2, 1, false",
    "OUTSIDE_BOTTOM_RIGHT, 2, 5, true",
    "INSIDE_TOP_RIGHT, 1, 9, false"
  })
  void onlyAButtonTheListWouldCoverStepsBeneathThePanel(
      ScreenButtonAnchor anchor, int count, int effects, boolean stepsBeneath) {
    assertEquals(
        stepsBeneath ? beneath(INVENTORY, count, HEIGHT) : anchored(anchor, INVENTORY, count),
        new ScreenButtonLayout(anchor, count).spots(INVENTORY, WIDTH, HEIGHT, effects));
  }

  @ParameterizedTest
  @EnumSource(
      value = ScreenButtonAnchor.class,
      names = {"OUTSIDE_TOP_RIGHT", "OUTSIDE_BOTTOM_RIGHT"})
  void onceTheButtonsStepBeneathThePanelTheyStayThereAsEffectsComeAndGo(ScreenButtonAnchor anchor) {
    final ScreenButtonLayout layout = new ScreenButtonLayout(anchor, 2);

    layout.spots(INVENTORY, WIDTH, HEIGHT, 6);

    for (final int effects : new int[] {0, 1, 3, 0}) {
      assertEquals(beneath(INVENTORY, 2, HEIGHT), layout.spots(INVENTORY, WIDTH, HEIGHT, effects));
    }
  }

  @ParameterizedTest
  @CsvSource({"0", "1", "4"})
  void aWindowWithNoRoomForTheListLeavesTheButtonsWhereTheyWere(int effects) {
    final ScreenPanel panel = new ScreenPanel(42, 37, 176, 166);

    assertEquals(
        anchored(ScreenButtonAnchor.OUTSIDE_TOP_RIGHT, panel, 2),
        new ScreenButtonLayout(ScreenButtonAnchor.OUTSIDE_TOP_RIGHT, 2)
            .spots(panel, 249, 240, effects));
  }

  @ParameterizedTest
  @CsvSource({
    "INSIDE_TOP_RIGHT, 0, 1, 274, 43",
    "INSIDE_TOP_RIGHT, 0, 2, 298, 43",
    "INSIDE_TOP_RIGHT, 1, 2, 298, 59",
    "OUTSIDE_TOP_RIGHT, 0, 1, 298, 43",
    "OUTSIDE_TOP_RIGHT, 1, 2, 298, 59",
    "OUTSIDE_BOTTOM_RIGHT, 0, 1, 298, 191",
    "OUTSIDE_BOTTOM_RIGHT, 1, 2, 298, 175"
  })
  void everyAnchorPutsTheButtonWhereItSays(
      ScreenButtonAnchor anchor, int index, int count, int expectedX, int expectedY) {
    assertEquals(
        new ScreenButtonLayout.Spot(expectedX, expectedY),
        anchored(anchor, CHEST, count).get(index));
  }

  @ParameterizedTest
  @EnumSource(ScreenButtonAnchor.class)
  void noTwoButtonsEverOverlap(ScreenButtonAnchor anchor) {
    for (int index = 0; index < 3; index++) {
      final ScreenButtonLayout.Spot here = anchored(anchor, CHEST, 4).get(index);
      final ScreenButtonLayout.Spot next = anchored(anchor, CHEST, 4).get(index + 1);

      assertTrue(
          Math.abs(here.x() - next.x()) >= ScreenButtonLayout.SIZE
              || Math.abs(here.y() - next.y()) >= ScreenButtonLayout.SIZE,
          anchor + " stacks buttons " + index + " and " + (index + 1) + " on top of each other");
    }
  }

  @ParameterizedTest
  @EnumSource(ScreenButtonAnchor.class)
  void everyAnchorFollowsThePanelRatherThanTheWindow(ScreenButtonAnchor anchor) {
    final ScreenButtonLayout.Spot here = anchored(anchor, CHEST, 1).get(0);
    final ScreenButtonLayout.Spot moved =
        anchored(
                anchor,
                new ScreenPanel(CHEST.x() + 30, CHEST.y() + 20, CHEST.width(), CHEST.height()),
                1)
            .get(0);

    assertEquals(here.x() + 30, moved.x());
    assertEquals(here.y() + 20, moved.y());
  }

  @ParameterizedTest
  @EnumSource(ScreenButtonAnchor.class)
  void noButtonEverLandsOnASlot(ScreenButtonAnchor anchor) {
    for (int index = 0; index < 3; index++) {
      final ScreenButtonLayout.Spot spot = anchored(anchor, CHEST, 3).get(index);
      final boolean insideThePanel =
          spot.x() + ScreenButtonLayout.SIZE > CHEST.x() && spot.x() < CHEST.x() + CHEST.width();

      assertTrue(
          !insideThePanel || spot.y() + ScreenButtonLayout.SIZE <= CHEST.y() + FIRST_SLOT_ROW,
          anchor + " puts button " + index + " over the slot grid");
    }
  }

  @ParameterizedTest
  @CsvSource({
    "0, 1, 300, 282, 210",
    "0, 2, 300, 266, 210",
    "1, 2, 300, 282, 210",
    "0, 3, 300, 250, 210",
    "0, 2, 224, 266, 210",
    "1, 2, 223, 282, 24"
  })
  void beneathLinesTheButtonsUpUnderThePanelsRightEdgeOrAboveItWhenTheWindowEnds(
      int index, int count, int screenHeight, int expectedX, int expectedY) {
    assertEquals(
        new ScreenButtonLayout.Spot(expectedX, expectedY),
        beneath(CHEST, count, screenHeight).get(index));
  }

  private static List<ScreenButtonLayout.Spot> vanillaChestSlots() {
    return IntStream.range(0, 54)
        .mapToObj(
            index ->
                new ScreenButtonLayout.Spot(
                    CHEST.x() + 7 + (index % 9) * 18, CHEST.y() + 17 + (index / 9) * 18))
        .toList();
  }

  private static List<ScreenButtonLayout.Spot> slotAt(int x, int y) {
    return List.of(new ScreenButtonLayout.Spot(CHEST.x() + x, CHEST.y() + y));
  }

  static Stream<Arguments> slotsAroundTheBand() {
    return Stream.of(
        Arguments.of("a vanilla chest", vanillaChestSlots(), true),
        Arguments.of("a screen with no slots", List.of(), true),
        Arguments.of("a slot raised into the band", slotAt(151, 3), false),
        Arguments.of("a slot overlapping the band by one pixel", slotAt(151, 16), false),
        Arguments.of("a slot sharing only the band's columns", slotAt(151, 17), true),
        Arguments.of("a slot sharing only the band's rows", slotAt(7, 3), true));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("slotsAroundTheBand")
  void theBandIsClearUnlessASlotOverlapsIt(
      String what, List<ScreenButtonLayout.Spot> slots, boolean clear) {
    assertEquals(clear, ScreenButtonLayout.isBandClear(CHEST, slots));
  }

  static Stream<Arguments> offers() {
    return Stream.of(
        Arguments.of(List.of(), List.of()),
        Arguments.of(List.of(true), List.of(0)),
        Arguments.of(List.of(false), List.of(ScreenButtonLayout.NO_PLACE)),
        Arguments.of(List.of(true, true), List.of(0, 1)),
        Arguments.of(List.of(true, false), List.of(0, ScreenButtonLayout.NO_PLACE)),
        Arguments.of(List.of(false, true), List.of(ScreenButtonLayout.NO_PLACE, 0)),
        Arguments.of(List.of(true, false, true), List.of(0, ScreenButtonLayout.NO_PLACE, 1)));
  }

  @ParameterizedTest
  @MethodSource("offers")
  void onlyTheOfferedButtonsTakeAPlaceInTheRow(List<Boolean> offered, List<Integer> places) {
    assertEquals(places, ScreenButtonLayout.placesOf(offered));
  }
}
