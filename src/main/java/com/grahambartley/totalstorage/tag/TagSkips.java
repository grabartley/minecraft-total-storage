package com.grahambartley.totalstorage.tag;

import com.grahambartley.totalstorage.TotalStorage;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

public record TagSkips(Map<TagSkipReason, Integer> byReason) {
  public static final TagSkips NONE = new TagSkips(Map.of());

  private static final String PREFIX = "command." + TotalStorage.MOD_ID + ".terminal.tags.skipped.";
  private static final String SEPARATOR = ", ";

  public TagSkips {
    byReason = tidied(byReason);
  }

  public static TagSkips of(TagSkipReason reason, int count) {
    return NONE.and(reason, count);
  }

  public TagSkips and(TagSkipReason reason) {
    return and(reason, 1);
  }

  public TagSkips and(TagSkipReason reason, int count) {
    if (reason == null || count <= 0) {
      return this;
    }
    final EnumMap<TagSkipReason, Integer> grown = new EnumMap<>(TagSkipReason.class);
    grown.putAll(byReason);
    grown.merge(reason, count, Integer::sum);
    return new TagSkips(grown);
  }

  public int total() {
    return byReason.values().stream().mapToInt(Integer::intValue).sum();
  }

  public int countOf(TagSkipReason reason) {
    return byReason.getOrDefault(reason, 0);
  }

  public boolean isEmpty() {
    return byReason.isEmpty();
  }

  public Text describe() {
    final MutableText named = Text.empty();
    boolean first = true;
    for (final TagSkipReason reason : TagSkipReason.values()) {
      final int count = countOf(reason);
      if (count == 0) {
        continue;
      }
      if (!first) {
        named.append(SEPARATOR);
      }
      named.append(reasonOf(reason, count));
      first = false;
    }
    return named;
  }

  private static Map<TagSkipReason, Integer> tidied(Map<TagSkipReason, Integer> raw) {
    if (raw == null || raw.isEmpty()) {
      return Map.of();
    }
    final EnumMap<TagSkipReason, Integer> kept = new EnumMap<>(TagSkipReason.class);
    for (final Map.Entry<TagSkipReason, Integer> entry : raw.entrySet()) {
      if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
        kept.put(entry.getKey(), entry.getValue());
      }
    }
    return Collections.unmodifiableMap(kept);
  }

  private static Text reasonOf(TagSkipReason reason, int count) {
    return Text.translatableWithFallback(PREFIX + reason.id(), "%s " + english(reason), count);
  }

  private static String english(TagSkipReason reason) {
    return switch (reason) {
      case MALFORMED -> "malformed";
      case PRESET_NAME -> "preset name";
      case TOO_LONG -> "too long";
      case ILLEGAL_NAME -> "illegal name";
      case NO_ROOM -> "over the limit";
    };
  }
}
