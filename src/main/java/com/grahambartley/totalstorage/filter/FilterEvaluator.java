package com.grahambartley.totalstorage.filter;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

public final class FilterEvaluator {
  private static final Pattern IDENTIFIER_WORDS = Pattern.compile("[_\\-]");

  private FilterEvaluator() {}

  public static MatchStrength strengthOf(FilterCandidate candidate, ItemFilter filter) {
    Objects.requireNonNull(candidate, "candidate");
    Objects.requireNonNull(filter, "filter");
    if (filter.isEmpty()) {
      return MatchStrength.EXACT;
    }
    if (!filter.combinationMode().matches(candidate.tags(), filter.activeTags())) {
      return MatchStrength.NONE;
    }
    final SearchQuery query = filter.query();
    for (final String term : query.tagTerms()) {
      if (!matchesAnyTag(candidate.tags(), term)) {
        return MatchStrength.NONE;
      }
    }
    if (!matchesAnyModId(candidate.modId(), query.modIdTerms())) {
      return MatchStrength.NONE;
    }
    return rankOf(candidate, query, filter.fuzzy());
  }

  private static MatchStrength rankOf(FilterCandidate candidate, SearchQuery query, boolean fuzzy) {
    MatchStrength weakest = MatchStrength.EXACT;
    for (final String term : query.nameTerms()) {
      final MatchStrength strength = termStrength(candidate, term, fuzzy);
      if (strength.compareTo(weakest) > 0) {
        weakest = strength;
      }
    }
    return weakest;
  }

  private static MatchStrength termStrength(FilterCandidate candidate, String term, boolean fuzzy) {
    if (FilterText.hasNamespace(term)) {
      return MatchStrength.literal(candidate.identifier(), term);
    }
    return MatchStrength.best(
        nameStrength(candidate.displayName(), term, fuzzy),
        nameStrength(candidate.path(), term, fuzzy));
  }

  private static MatchStrength nameStrength(String name, String term, boolean fuzzy) {
    return fuzzy ? MatchStrength.of(name, term) : MatchStrength.literal(name, term);
  }

  private static boolean matchesAnyTag(Set<String> tags, String term) {
    for (final String tag : tags) {
      if (identifies(tag, term)) {
        return true;
      }
    }
    return false;
  }

  private static boolean matchesAnyModId(String modId, List<String> terms) {
    if (terms.isEmpty()) {
      return true;
    }
    for (final String term : terms) {
      if (identifies(modId, term)) {
        return true;
      }
    }
    return false;
  }

  private static boolean identifies(String identifier, String term) {
    for (final String word : IDENTIFIER_WORDS.split(identifier)) {
      final MatchStrength strength = MatchStrength.literal(word, term);
      if (strength == MatchStrength.EXACT || strength == MatchStrength.PREFIX) {
        return true;
      }
    }
    final MatchStrength whole = MatchStrength.literal(identifier, term);
    return whole == MatchStrength.EXACT || whole == MatchStrength.PREFIX;
  }
}
