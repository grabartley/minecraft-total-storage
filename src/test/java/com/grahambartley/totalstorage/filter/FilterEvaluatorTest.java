package com.grahambartley.totalstorage.filter;

import static com.grahambartley.totalstorage.filter.TestCandidates.COBBLESTONE;
import static com.grahambartley.totalstorage.filter.TestCandidates.COGWHEEL;
import static com.grahambartley.totalstorage.filter.TestCandidates.COOKED_BEEF;
import static com.grahambartley.totalstorage.filter.TestCandidates.CREATE_WRENCH;
import static com.grahambartley.totalstorage.filter.TestCandidates.DARK_OAK_CHEST;
import static com.grahambartley.totalstorage.filter.TestCandidates.IRON_PICKAXE;
import static com.grahambartley.totalstorage.filter.TestCandidates.UNTAGGED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class FilterEvaluatorTest {
  private static final FilterCandidate CHEST =
      new FilterCandidate("minecraft:chest", "Chest", Set.of("storage"));

  private static List<FilterCandidate> filter(ItemFilter filter) {
    return TestCandidates.all().stream()
        .filter(candidate -> FilterEvaluator.strengthOf(candidate, filter).isMatch())
        .toList();
  }

  private static Stream<Arguments> tagCombinations() {
    return Stream.of(
        Arguments.of(TagCombinationMode.AND, Set.of("wood"), List.of(DARK_OAK_CHEST, COGWHEEL)),
        Arguments.of(TagCombinationMode.AND, Set.of("wood", "storage"), List.of(DARK_OAK_CHEST)),
        Arguments.of(TagCombinationMode.AND, Set.of("wood", "redstone"), List.of(COGWHEEL)),
        Arguments.of(TagCombinationMode.AND, Set.of("wood", "tools"), List.of()),
        Arguments.of(TagCombinationMode.OR, Set.of("wood"), List.of(DARK_OAK_CHEST, COGWHEEL)),
        Arguments.of(
            TagCombinationMode.OR,
            Set.of("wood", "tools"),
            List.of(DARK_OAK_CHEST, IRON_PICKAXE, COGWHEEL, CREATE_WRENCH)),
        Arguments.of(
            TagCombinationMode.OR, Set.of("storage", "food"), List.of(DARK_OAK_CHEST, COOKED_BEEF)),
        Arguments.of(TagCombinationMode.OR, Set.of("brewing"), List.of()));
  }

  @ParameterizedTest
  @MethodSource("tagCombinations")
  void tagFiltersCombineByMode(
      TagCombinationMode mode, Set<String> activeTags, List<FilterCandidate> expected) {
    assertEquals(expected, filter(new ItemFilter(activeTags, mode, SearchQuery.EMPTY)));
  }

  private static Stream<Arguments> searches() {
    return Stream.of(
        Arguments.of("dch", List.of()),
        Arguments.of("iron", List.of(IRON_PICKAXE)),
        Arguments.of("minecraft:cobblestone", List.of(COBBLESTONE)),
        Arguments.of("#tools", List.of(IRON_PICKAXE, CREATE_WRENCH)),
        Arguments.of("#wood", List.of(DARK_OAK_CHEST, COGWHEEL)),
        Arguments.of("@create", List.of(COGWHEEL, CREATE_WRENCH)),
        Arguments.of("@some_mod", List.of(UNTAGGED)),
        Arguments.of("@create cog", List.of(COGWHEEL)),
        Arguments.of("@create #tools", List.of(CREATE_WRENCH)),
        Arguments.of("#wood #redstone", List.of(COGWHEEL)),
        Arguments.of("@create @some_mod", List.of(COGWHEEL, CREATE_WRENCH, UNTAGGED)),
        Arguments.of("nothing_matches_this", List.of()));
  }

  @ParameterizedTest
  @MethodSource("searches")
  void eachSearchPrefixIsHonouredAloneAndWithFreeText(String raw, List<FilterCandidate> expected) {
    assertEquals(expected, filter(ItemFilter.ofQuery(SearchQuery.parse(raw))));
  }

  private static Stream<Arguments> fuzzySearches() {
    return Stream.of(
        Arguments.of("dch", true, List.of(DARK_OAK_CHEST)),
        Arguments.of("dch", false, List.of()),
        Arguments.of("@create cgw", true, List.of(COGWHEEL)),
        Arguments.of("@create cgw", false, List.of()),
        Arguments.of("#stn", true, List.of()),
        Arguments.of("chest", false, List.of(DARK_OAK_CHEST)));
  }

  @ParameterizedTest
  @MethodSource("fuzzySearches")
  void nameTermsMatchLettersInOrderOnlyWhenTheFilterIsFuzzy(
      String raw, boolean fuzzy, List<FilterCandidate> expected) {
    assertEquals(expected, filter(ItemFilter.ofQuery(SearchQuery.parse(raw)).withFuzzy(fuzzy)));
  }

  private static Stream<Arguments> identifierTerms() {
    return Stream.of(
        Arguments.of("#stone", List.of(COBBLESTONE)),
        Arguments.of("#red", List.of(COGWHEEL)),
        Arguments.of("#tone", List.of()),
        Arguments.of("#blocks", List.of(COBBLESTONE)),
        Arguments.of("#drops", List.of(COOKED_BEEF)),
        Arguments.of("#_drops", List.of()),
        Arguments.of("#stne", List.of()),
        Arguments.of("@cre", List.of(COGWHEEL, CREATE_WRENCH)),
        Arguments.of("@eate", List.of()),
        Arguments.of("@crt", List.of()),
        Arguments.of("@some", List.of(UNTAGGED)),
        Arguments.of("@mod", List.of(UNTAGGED)),
        Arguments.of("@od", List.of()));
  }

  @ParameterizedTest
  @MethodSource("identifierTerms")
  void tagAndModTermsMatchAnIdentifierByExactOrPrefixOnly(
      String raw, List<FilterCandidate> expected) {
    assertEquals(expected, filter(ItemFilter.ofQuery(SearchQuery.parse(raw))));
  }

  @ParameterizedTest
  @MethodSource("baseKitTerms")
  void aMultiWordTagIsFoundByItsWholeIdOrAnyWordsPrefix(String raw, boolean expected) {
    FilterCandidate kit =
        new FilterCandidate("minecraft:torch", "Torch", Set.of(FilterText.tagId("Base Kit")));

    assertEquals(expected, accepts(kit, ItemFilter.ofQuery(SearchQuery.parse(raw))));
  }

  private static Stream<Arguments> baseKitTerms() {
    return Stream.of(
        Arguments.of("#base-kit", true),
        Arguments.of("#base", true),
        Arguments.of("#kit", true),
        Arguments.of("#it", false),
        Arguments.of("#bkit", false));
  }

  @Test
  void searchNarrowsWithinTheActiveTagsRatherThanSearchingPastThem() {
    ItemFilter filter =
        new ItemFilter(Set.of("tools"), TagCombinationMode.AND, SearchQuery.parse("@create"));

    assertEquals(List.of(CREATE_WRENCH), filter(filter));
  }

  @Test
  void aSearchThatMatchesOnlyOutsideTheActiveTagsReturnsNothing() {
    ItemFilter filter =
        new ItemFilter(Set.of("food"), TagCombinationMode.AND, SearchQuery.parse("@create"));

    assertTrue(filter(filter).isEmpty());
  }

  @Test
  void anEmptyFilterMatchesTheWholeNetwork() {
    assertEquals(TestCandidates.all(), filter(ItemFilter.NONE));
  }

  @ParameterizedTest
  @EnumSource(TagCombinationMode.class)
  void noActiveTagsMatchesTheWholeNetworkUnderEitherMode(TagCombinationMode mode) {
    assertEquals(TestCandidates.all(), filter(new ItemFilter(Set.of(), mode, SearchQuery.EMPTY)));
  }

  @Test
  void aFilterMatchingNothingReturnsEmptyRatherThanEverything() {
    assertTrue(
        filter(new ItemFilter(Set.of("brewing"), TagCombinationMode.AND, SearchQuery.EMPTY))
            .isEmpty());
    assertTrue(filter(ItemFilter.ofQuery(SearchQuery.parse("#brewing"))).isEmpty());
    assertTrue(filter(ItemFilter.ofQuery(SearchQuery.parse("@nonexistent_mod"))).isEmpty());
  }

  @Test
  void anUntaggedItemIsExcludedByAnyActiveTag() {
    assertFalse(
        accepts(
            UNTAGGED, new ItemFilter(Set.of("tools"), TagCombinationMode.OR, SearchQuery.EMPTY)));
    assertTrue(accepts(UNTAGGED, ItemFilter.NONE));
  }

  @Test
  void nullArgumentsAreRejectedRatherThanSilentlyMatching() {
    assertThrows(
        NullPointerException.class, () -> FilterEvaluator.strengthOf(null, ItemFilter.NONE));
    assertThrows(NullPointerException.class, () -> FilterEvaluator.strengthOf(COBBLESTONE, null));
  }

  private static boolean accepts(FilterCandidate candidate, ItemFilter filter) {
    return FilterEvaluator.strengthOf(candidate, filter).isMatch();
  }

  private static MatchStrength rankOf(FilterCandidate candidate, String raw) {
    return FilterEvaluator.strengthOf(
        candidate, ItemFilter.ofQuery(SearchQuery.parse(raw)).withFuzzy(true));
  }

  @ParameterizedTest
  @CsvSource({
    "chest,true,EXACT",
    "che,true,PREFIX",
    "hes,true,SUBSTRING",
    "cst,true,FUZZY",
    "minecraft:chest,true,EXACT",
    "minecraft:ch,true,PREFIX",
    "chest,false,EXACT",
    "che,false,PREFIX",
    "hes,false,SUBSTRING",
    "cst,false,NONE",
    "minecraft:chest,false,EXACT",
    "minecraft:ch,false,PREFIX",
    "minecraft:cst,true,NONE"
  })
  void aQueryIsRankedByHowCloselyItNamesTheItem(String raw, boolean fuzzy, MatchStrength expected) {
    assertEquals(
        expected,
        FilterEvaluator.strengthOf(
            CHEST, ItemFilter.ofQuery(SearchQuery.parse(raw)).withFuzzy(fuzzy)));
  }

  @ParameterizedTest
  @CsvSource({"Steak,stk,true,FUZZY", "Steak,stk,false,NONE", "Steak,ckdbf,true,FUZZY"})
  void fuzzyMatchingReachesBothTheDisplayNameAndTheIdentifierPathOnlyWhenAskedFor(
      String displayName, String term, boolean fuzzy, MatchStrength expected) {
    final FilterCandidate steak =
        new FilterCandidate("minecraft:cooked_beef", displayName, Set.of("food"));
    assertEquals(
        expected,
        FilterEvaluator.strengthOf(
            steak, ItemFilter.ofQuery(SearchQuery.parse(term)).withFuzzy(fuzzy)));
  }

  @Test
  void theDisplayNameAndTheIdentifierPathAreBothRankedAndTheBetterOneWins() {
    final FilterCandidate steak =
        new FilterCandidate("minecraft:cooked_beef", "Steak", Set.of("food"));
    assertEquals(MatchStrength.EXACT, rankOf(steak, "steak"));
    assertEquals(MatchStrength.PREFIX, rankOf(steak, "cooked"));
  }

  @Test
  void theNamespaceIsNotSomethingABareTermCanRankAgainst() {
    assertEquals(MatchStrength.NONE, rankOf(CHEST, "minecraft"));
  }

  @Test
  void aQueryOfSeveralTermsIsOnlyAsGoodAsItsWeakestOne() {
    final FilterCandidate darkOakChest =
        new FilterCandidate("minecraft:dark_oak_chest", "Dark Oak Chest", Set.of("wood"));
    assertEquals(MatchStrength.PREFIX, rankOf(darkOakChest, "dark"));
    assertEquals(MatchStrength.FUZZY, rankOf(darkOakChest, "dark dkchst"));
  }

  @Test
  void tagsAndModIdentifiersAreNotRankedAtAll() {
    assertEquals(MatchStrength.EXACT, rankOf(CHEST, "#storage @minecraft"));
    assertEquals(MatchStrength.EXACT, FilterEvaluator.strengthOf(CHEST, ItemFilter.NONE));
  }

  @Test
  void aTagOrModTermBesideTextLeavesTheTextDecidingTheRank() {
    assertEquals(MatchStrength.PREFIX, rankOf(CHEST, "@minecraft che"));
  }

  @Test
  void aTermIsRankedAgainstOneCandidateAtATime() {
    assertEquals(
        MatchStrength.PREFIX,
        FilterEvaluator.strengthOf(
            CHEST, ItemFilter.ofQuery(SearchQuery.parse("che")).withFuzzy(false)));
    assertEquals(
        MatchStrength.NONE,
        FilterEvaluator.strengthOf(
            CHEST, ItemFilter.ofQuery(SearchQuery.parse("diamond")).withFuzzy(true)));
  }

  @Test
  void aRowKeptOutByAGateIsNotGradedByItsText() {
    final ItemFilter gated = ItemFilter.ofQuery(SearchQuery.parse("#storage @create ch"));
    assertEquals(MatchStrength.PREFIX, rankOf(CHEST, "ch"));
    assertEquals(MatchStrength.NONE, FilterEvaluator.strengthOf(CHEST, gated));
    assertEquals(
        MatchStrength.PREFIX,
        FilterEvaluator.strengthOf(
            CHEST, ItemFilter.ofQuery(SearchQuery.parse("#storage @minecraft ch"))));
  }
}
