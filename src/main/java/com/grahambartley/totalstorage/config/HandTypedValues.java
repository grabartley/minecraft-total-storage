package com.grahambartley.totalstorage.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.LegacyReader;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class HandTypedValues implements LegacyReader {
  private static final BigDecimal LOWEST = BigDecimal.valueOf(Integer.MIN_VALUE);
  private static final BigDecimal HIGHEST = BigDecimal.valueOf(Integer.MAX_VALUE);

  @Override
  public Optional<JsonObject> read(JsonObject old) {
    return Optional.of(tidied(old));
  }

  private static JsonObject tidied(JsonObject values) {
    final JsonObject tidy = new JsonObject();
    for (final Map.Entry<String, JsonElement> entry : values.entrySet()) {
      tidy.add(entry.getKey(), tidied(entry.getValue()));
    }
    return tidy;
  }

  private static JsonElement tidied(JsonElement value) {
    if (value.isJsonObject()) {
      return tidied(value.getAsJsonObject());
    }
    if (!value.isJsonPrimitive() || value.getAsJsonPrimitive().isBoolean()) {
      return value;
    }
    final String text = value.getAsString().trim().toLowerCase(Locale.ROOT);
    if (text.equals("true") || text.equals("false")) {
      return new JsonPrimitive(Boolean.parseBoolean(text));
    }
    try {
      return new JsonPrimitive(new BigDecimal(text).max(LOWEST).min(HIGHEST).intValue());
    } catch (NumberFormatException word) {
      return new JsonPrimitive(text);
    }
  }
}
