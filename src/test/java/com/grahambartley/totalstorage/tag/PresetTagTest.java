package com.grahambartley.totalstorage.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class PresetTagTest {

  @ParameterizedTest
  @EnumSource(PresetTag.class)
  void everyPresetRoundTripsThroughItsId(PresetTag preset) {
    assertEquals(Optional.of(preset), PresetTag.fromId(preset.id()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"  food  ", "FOOD", "Food"})
  void anIdIsMatchedIgnoringSurroundingSpaceAndCase(String id) {
    assertEquals(Optional.of(PresetTag.FOOD), PresetTag.fromId(id));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "not_a_preset", "preset/food", "tools_and_weapons"})
  void anUnknownIdResolvesToNothingRatherThanThrowing(String id) {
    assertEquals(Optional.empty(), PresetTag.fromId(id));
  }

  @Test
  void aNullIdResolvesToNothing() {
    assertEquals(Optional.empty(), PresetTag.fromId(null));
  }

  @Test
  void thePresetListCannotBeAddedTo() {
    List<PresetTag> presets = PresetTag.all();

    assertThrows(UnsupportedOperationException.class, () -> presets.add(PresetTag.FOOD));
  }

  @Test
  void theFallbackIsLastSoItSitsAtTheBottomOfTheFilterColumn() {
    List<PresetTag> presets = PresetTag.all();

    assertSame(PresetTag.FALLBACK, presets.get(presets.size() - 1));
  }

  @Test
  void anItemMatchingNothingIsFiledUnderTheFallback() {
    assertEquals(Set.of(PresetTag.FALLBACK), PresetTag.assign(List.of()));
  }

  @ParameterizedTest
  @EnumSource(value = PresetTag.class, names = "MISCELLANEOUS", mode = EnumSource.Mode.EXCLUDE)
  void anItemMatchingOnePresetIsFiledUnderJustThatPreset(PresetTag preset) {
    assertEquals(Set.of(preset), PresetTag.assign(List.of(preset)));
  }

  @Test
  void anItemMayHoldSeveralPresetsAtOnce() {
    Set<PresetTag> assigned = PresetTag.assign(List.of(PresetTag.WOOD, PresetTag.BUILDING_BLOCKS));

    assertEquals(Set.of(PresetTag.WOOD, PresetTag.BUILDING_BLOCKS), assigned);
  }

  @Test
  void theFallbackIsNeverCombinedWithARealMatch() {
    Set<PresetTag> assigned = PresetTag.assign(List.of(PresetTag.FALLBACK, PresetTag.FOOD));

    assertEquals(Set.of(PresetTag.FOOD), assigned);
  }

  @Test
  void aMatchOnTheFallbackAloneStillMeansTheFallback() {
    assertEquals(Set.of(PresetTag.FALLBACK), PresetTag.assign(List.of(PresetTag.FALLBACK)));
  }

  @Test
  void aRepeatedMatchIsCountedOnce() {
    Set<PresetTag> assigned =
        PresetTag.assign(List.of(PresetTag.STONE, PresetTag.STONE, PresetTag.STONE));

    assertEquals(1, assigned.size());
    assertEquals(Set.of(PresetTag.STONE), assigned);
  }

  @Test
  void aNullMatchIsIgnoredRatherThanThrowing() {
    List<PresetTag> matched = new ArrayList<>();
    matched.add(null);
    matched.add(PresetTag.TOOLS);

    assertEquals(Set.of(PresetTag.TOOLS), PresetTag.assign(matched));
  }

  @Test
  void nothingButNullsStillFallsBack() {
    List<PresetTag> matched = new ArrayList<>();
    matched.add(null);

    assertEquals(Set.of(PresetTag.FALLBACK), PresetTag.assign(matched));
  }

  @ParameterizedTest
  @MethodSource("shuffledMatches")
  void theAssignedPresetsComeBackInFilterColumnOrderHoweverTheyWereMatched(
      List<PresetTag> matched) {
    List<PresetTag> assigned = List.copyOf(PresetTag.assign(matched));

    assertEquals(
        matched.stream().distinct().sorted(java.util.Comparator.naturalOrder()).toList(), assigned);
  }

  static List<List<PresetTag>> shuffledMatches() {
    List<PresetTag> tagged =
        PresetTag.all().stream().filter(preset -> preset != PresetTag.FALLBACK).toList();
    List<List<PresetTag>> rotations = new ArrayList<>();
    for (int offset = 0; offset < tagged.size(); offset++) {
      List<PresetTag> rotated = new ArrayList<>(tagged);
      Collections.rotate(rotated, offset);
      rotations.add(List.copyOf(rotated));
    }
    return rotations;
  }

  @Test
  void theAssignedPresetsCannotBeAddedTo() {
    Set<PresetTag> assigned = PresetTag.assign(List.of(PresetTag.FOOD));

    assertThrows(UnsupportedOperationException.class, () -> assigned.add(PresetTag.WOOD));
  }
}
