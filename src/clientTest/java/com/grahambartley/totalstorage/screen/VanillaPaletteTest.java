package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class VanillaPaletteTest {
  @ParameterizedTest(name = "{0}")
  @CsvSource({"0x000000, 0xFF000000", "0xC6C6C6, 0xFFC6C6C6", "0x40C6C6C6, 0xFFC6C6C6"})
  void anOpaqueColourHasFullAlphaAndKeepsItsRgb(String colour, String expected) {
    assertEquals(
        Integer.parseUnsignedInt(expected.substring(2), 16),
        VanillaPalette.opaque(Integer.parseUnsignedInt(colour.substring(2), 16)));
  }
}
