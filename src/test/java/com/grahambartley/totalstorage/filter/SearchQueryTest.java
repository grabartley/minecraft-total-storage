package com.grahambartley.totalstorage.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class SearchQueryTest {

  @Test
  void theEmptyQueryHasNoTermsOfAnyKind() {
    assertTrue(SearchQuery.EMPTY.isEmpty());
    assertTrue(SearchQuery.EMPTY.nameTerms().isEmpty());
    assertTrue(SearchQuery.EMPTY.tagTerms().isEmpty());
    assertTrue(SearchQuery.EMPTY.modIdTerms().isEmpty());
  }

  @Test
  void aQueryWithAnyTermIsNotEmpty() {
    assertFalse(new SearchQuery(List.of("gear"), List.of(), List.of()).isEmpty());
    assertFalse(new SearchQuery(List.of(), List.of("ores"), List.of()).isEmpty());
    assertFalse(new SearchQuery(List.of(), List.of(), List.of("create")).isEmpty());
  }

  @Test
  void termsAreNormalisedOnConstruction() {
    SearchQuery query = new SearchQuery(List.of(" Gear "), List.of("ORES"), List.of(" Create"));

    assertEquals(List.of("gear"), query.nameTerms());
    assertEquals(List.of("ores"), query.tagTerms());
    assertEquals(List.of("create"), query.modIdTerms());
  }

  @Test
  void blankAndNullTermsAreDroppedRatherThanMatchingEverything() {
    SearchQuery query = new SearchQuery(Arrays.asList("gear", "  ", null, ""), null, null);

    assertEquals(List.of("gear"), query.nameTerms());
    assertTrue(query.tagTerms().isEmpty());
    assertTrue(query.modIdTerms().isEmpty());
  }

  @Test
  void aQueryOfOnlyBlanksIsEmpty() {
    assertTrue(new SearchQuery(List.of("  "), List.of(""), List.of(" ")).isEmpty());
  }

  @Test
  void termListsRejectMutation() {
    SearchQuery query = new SearchQuery(List.of("gear"), List.of(), List.of());

    assertThrows(UnsupportedOperationException.class, () -> query.nameTerms().add("extra"));
  }

  @Test
  void mutatingTheSourceListDoesNotChangeTheQuery() {
    List<String> source = new ArrayList<>(List.of("gear"));
    SearchQuery query = new SearchQuery(source, List.of(), List.of());
    source.add("extra");

    assertEquals(List.of("gear"), query.nameTerms());
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"   ", "\t\n"})
  void nothingTypedParsesToTheEmptyQuery(String raw) {
    assertSame(SearchQuery.EMPTY, SearchQuery.parse(raw));
  }

  @Test
  void bareTextBecomesNameTerms() {
    SearchQuery query = SearchQuery.parse("dark oak");

    assertEquals(List.of("dark", "oak"), query.nameTerms());
    assertTrue(query.tagTerms().isEmpty());
    assertTrue(query.modIdTerms().isEmpty());
  }

  @Test
  void hashPrefixedTermsBecomeTagTerms() {
    assertEquals(List.of("ores"), SearchQuery.parse("#ores").tagTerms());
  }

  @Test
  void atPrefixedTermsBecomeModIdTerms() {
    assertEquals(List.of("create"), SearchQuery.parse("@create").modIdTerms());
  }

  @Test
  void prefixesCombineWithBareText() {
    SearchQuery query = SearchQuery.parse("@create gear #tools");

    assertEquals(List.of("gear"), query.nameTerms());
    assertEquals(List.of("tools"), query.tagTerms());
    assertEquals(List.of("create"), query.modIdTerms());
  }

  @Test
  void termsAreNormalisedAsTheyAreParsed() {
    SearchQuery query = SearchQuery.parse("  @Create   Gear   #Tools  ");

    assertEquals(List.of("gear"), query.nameTerms());
    assertEquals(List.of("tools"), query.tagTerms());
    assertEquals(List.of("create"), query.modIdTerms());
  }

  @ParameterizedTest
  @ValueSource(strings = {"#", "@", "# @"})
  void aPrefixWithNothingAfterItIsDroppedRatherThanMatchingEverything(String raw) {
    assertTrue(SearchQuery.parse(raw).isEmpty());
  }

  @Test
  void aPrefixCharacterInsideATermIsPlainText() {
    SearchQuery query = SearchQuery.parse("minecraft:iron_ore");

    assertEquals(List.of("minecraft:iron_ore"), query.nameTerms());
    assertTrue(query.tagTerms().isEmpty());
  }

  @Test
  void repeatedPrefixesAreKeptSeparatelySoEachIsHonoured() {
    SearchQuery query = SearchQuery.parse("#ores #tools @create @minecraft");

    assertEquals(List.of("ores", "tools"), query.tagTerms());
    assertEquals(List.of("create", "minecraft"), query.modIdTerms());
  }
}
