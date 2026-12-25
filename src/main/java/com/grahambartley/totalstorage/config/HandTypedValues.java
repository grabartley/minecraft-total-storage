package com.grahambartley.totalstorage.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.LegacyReader;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class HandTypedValues implements LegacyReader {
  private static final Set<String> FLAGS =
      Set.of(
          "sortButtonEnabled",
          "quickStackEnabled",
          "depositAllSkipsHotbar",
          "sortButtonVisible",
          "lockedSlotTintVisible");
  private static final BigDecimal LOWEST = BigDecimal.valueOf(Integer.MIN_VALUE);
  private static final BigDecimal HIGHEST = BigDecimal.valueOf(Integer.MAX_VALUE);

  @Override
  public Optional<JsonObject> read(JsonObject old) {
    final JsonObject tidy = new JsonObject();
    for (final Map.Entry<String, JsonElement> entry : old.entrySet()) {
      tidy.add(entry.getKey(), tidied(entry.getKey(), entry.getValue()));
    }
    return Optional.of(tidy);
  }

  private static JsonElement tidied(String key, JsonElement value) {
    if (value.isJsonObject()) {
      return flags(value.getAsJsonObject());
    }
    if (!value.isJsonPrimitive()) {
      return value;
    }
    return FLAGS.contains(key) ? flag(value) : numberOrWord(value);
  }

  private static JsonObject flags(JsonObject values) {
    final JsonObject flags = new JsonObject();
    for (final Map.Entry<String, JsonElement> entry : values.entrySet()) {
      flags.add(entry.getKey(), flag(entry.getValue()));
    }
    return flags;
  }

  private static JsonElement flag(JsonElement value) {
    return value.isJsonPrimitive() ? new JsonPrimitive(value.getAsBoolean()) : value;
  }

  private static JsonElement numberOrWord(JsonElement value) {
    final String text = value.getAsString().trim().toLowerCase(Locale.ROOT);
    try {
      return new JsonPrimitive(new BigDecimal(text).max(LOWEST).min(HIGHEST).intValue());
    } catch (NumberFormatException word) {
      return new JsonPrimitive(text);
    }
  }
}
