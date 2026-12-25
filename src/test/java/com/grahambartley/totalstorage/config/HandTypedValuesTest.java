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
        "4294967320, 24",
        "\"24\", 24",
        "\"+24\", 24",
        "\" 24 \", \"24\"",
        "\"24.7\", \"24.7\"",
        "\"2e1\", \"2e1\"",
        "\"5000000000\", \"5000000000\"",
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
      value = {
        "true, true",
        "false, false",
        "\"TRUE\", true",
        "\"False\", false",
        "0, false",
        "1, false",
        "\"off\", false",
        "\"yes\", false",
        "\"\", false",
        "null, null",
        "[true], [true]"
      })
  void onlyTheWordTrueTurnsAFlagOn(String typed, String meant) {
    assertEquals(object(flags(meant)), read(flags(typed)));
  }

  @ParameterizedTest(name = "{0} reads as {1}")
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "{\"chest\": true, \"minecraft:chest\": false} | {\"minecraft:chest\": false}",
        "{\"minecraft:chest\": false, \"chest\": true} | {\"minecraft:chest\": true}",
        "{\"chest\": true, \"minecraft:chest\": null} | {\"minecraft:chest\": true}",
        "{\"chest\": null, \"minecraft:chest\": true} | {\"minecraft:chest\": true}",
        "{\"Not An Id\": true} | {\"Not An Id\": true}",
      })
  void aBlockListedTwiceKeepsItsLastUsableAnswer(String typed, String meant) {
    assertEquals(
        object("{\"containerEligibilityOverrides\": " + meant + "}"),
        read("{\"containerEligibilityOverrides\": " + typed + "}"));
  }

  private static String flags(String value) {
    return """
    {
      "sortButtonEnabled": %1$s,
      "quickStackEnabled": %1$s,
      "depositAllSkipsHotbar": %1$s,
      "sortButtonVisible": %1$s,
      "lockedSlotTintVisible": %1$s,
      "containerEligibilityOverrides": {"minecraft:barrel": %1$s, "Mod:Crate": %1$s}
    }
    """
        .formatted(value);
  }

  private JsonObject read(String json) {
    return reader.read(object(json)).orElseThrow();
  }

  private static JsonObject object(String json) {
    return JsonParser.parseString(json).getAsJsonObject();
  }
}
