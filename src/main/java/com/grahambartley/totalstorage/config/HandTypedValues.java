package com.grahambartley.totalstorage.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.grahambartley.shared.config.api.LegacyReader;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.Identifier;

public final class HandTypedValues implements LegacyReader {
  private static final Set<String> FLAGS =
      Set.of(
          "sortButtonEnabled",
          "quickStackEnabled",
          "depositAllSkipsHotbar",
          "sortButtonVisible",
          "lockedSlotTintVisible");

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
      final String id = fullId(entry.getKey());
      if (entry.getValue().isJsonPrimitive() || !flags.has(id)) {
        flags.add(id, flag(entry.getValue()));
      }
    }
    return flags;
  }

  private static String fullId(String typed) {
    final Identifier id = Identifier.tryParse(typed);
    return id == null ? typed : id.toString();
  }

  private static JsonElement flag(JsonElement value) {
    return value.isJsonPrimitive() ? new JsonPrimitive(value.getAsBoolean()) : value;
  }

  private static JsonElement numberOrWord(JsonElement value) {
    try {
      return new JsonPrimitive(value.getAsInt());
    } catch (NumberFormatException word) {
      return new JsonPrimitive(value.getAsString().trim().toLowerCase(Locale.ROOT));
    }
  }
}
