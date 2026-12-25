package com.grahambartley.totalstorage.filter;

import java.util.ArrayList;
import java.util.List;

public record SearchQuery(List<String> nameTerms, List<String> tagTerms, List<String> modIdTerms) {
  private static final char TAG_PREFIX = '#';
  private static final char MOD_ID_PREFIX = '@';

  public static final SearchQuery EMPTY = new SearchQuery(List.of(), List.of(), List.of());

  public SearchQuery {
    nameTerms = normalisedCopy(nameTerms);
    tagTerms = normalisedCopy(tagTerms);
    modIdTerms = normalisedCopy(modIdTerms);
  }

  public static SearchQuery parse(String raw) {
    if (FilterText.isBlank(raw)) {
      return SearchQuery.EMPTY;
    }
    final List<String> nameTerms = new ArrayList<>();
    final List<String> tagTerms = new ArrayList<>();
    final List<String> modIdTerms = new ArrayList<>();
    for (final String token : raw.trim().split("\\s+")) {
      if (token.isEmpty()) {
        continue;
      }
      switch (token.charAt(0)) {
        case TAG_PREFIX -> tagTerms.add(token.substring(1));
        case MOD_ID_PREFIX -> modIdTerms.add(token.substring(1));
        default -> nameTerms.add(token);
      }
    }
    return new SearchQuery(nameTerms, tagTerms, modIdTerms);
  }

  private static List<String> normalisedCopy(List<String> terms) {
    if (terms == null || terms.isEmpty()) {
      return List.of();
    }
    final List<String> normalised = new ArrayList<>(terms.size());
    for (final String term : terms) {
      final String candidate = FilterText.normalise(term);
      if (!candidate.isEmpty()) {
        normalised.add(candidate);
      }
    }
    return List.copyOf(normalised);
  }

  public boolean isEmpty() {
    return nameTerms.isEmpty() && tagTerms.isEmpty() && modIdTerms.isEmpty();
  }
}
