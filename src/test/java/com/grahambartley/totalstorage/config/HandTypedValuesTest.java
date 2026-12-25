package com.grahambartley.totalstorage.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HandTypedValuesTest {
  private final HandTypedValues reader = new HandTypedValues();

  @ParameterizedTest(name = "{0} reads as {1}")
  @CsvSource(
      quoteCharacter = '`',
      value = {
        "24, 24",
        "12.9, 12",
        "-3.5, -3",
        "1e999999999, 2147483647",
        "-1e999999999, -2147483648",
        "\"24\", 24",
        "\" 24 \", 24",
        "true, true",
        "\"TRUE\", true",
        "\" False \", false",
        "\"Display_Name\", \"display_name\"",
        "\" OWNER \", \"owner\"",
        "null, null",
        "[1], [1]",
      })
  void aValueIsReadTheWayItWasMeant(String typed, String meant) {
    assertEquals(object("{\"key\": " + meant + "}"), read("{\"key\": " + typed + "}"));
  }

  @ParameterizedTest(name = "{0} reads as {1}")
  @CsvSource(
      quoteCharacter = '`',
      value = {"\"False\", false", "true, true", "\"maybe\", \"maybe\""})
  void aValueInsideAnObjectIsReadTheSameWayUnderItsOwnKey(String typed, String meant) {
    assertEquals(
        object("{\"blocks\": {\"minecraft:barrel\": " + meant + "}}"),
        read("{\"blocks\": {\"minecraft:barrel\": " + typed + "}}"));
  }

  private JsonObject read(String json) {
    return reader.read(object(json)).orElseThrow();
  }

  private static JsonObject object(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }
}
