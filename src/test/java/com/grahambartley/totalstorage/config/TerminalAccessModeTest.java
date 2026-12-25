package com.grahambartley.totalstorage.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TerminalAccessModeTest {
  @ParameterizedTest
  @EnumSource(TerminalAccessMode.class)
  void everyModeRoundTripsThroughItsId(TerminalAccessMode mode) {
    assertEquals(Optional.of(mode), TerminalAccessMode.fromId(mode.id()));
  }

  @ParameterizedTest
  @ValueSource(strings = {"OWNER", " owner ", "Owner"})
  void parsingIgnoresCaseAndSurroundingSpace(String id) {
    assertEquals(Optional.of(TerminalAccessMode.OWNER), TerminalAccessMode.fromId(id));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"admin", "owner-only"})
  void anUnrecognisedIdIsEmpty(String id) {
    assertTrue(TerminalAccessMode.fromId(id).isEmpty());
  }
}
