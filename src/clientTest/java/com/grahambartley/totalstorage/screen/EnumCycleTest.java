package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.storage.ContainerRole;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EnumCycleTest {
  @ParameterizedTest
  @CsvSource({"OWNER, TRUSTED", "TRUSTED, OPEN", "OPEN, OWNER"})
  void accessOpensUpOneStepAtATimeAndStepsBackTheSameWay(
      TerminalAccessMode from, TerminalAccessMode to) {
    assertEquals(to, EnumCycle.next(from));
    assertEquals(from, EnumCycle.previous(to));
  }

  @ParameterizedTest
  @CsvSource({"GENERAL, FILTERED", "FILTERED, EXCLUDED", "EXCLUDED, GENERAL"})
  void aRoleTightensOneStepAtATimeAndStepsBackTheSameWay(ContainerRole from, ContainerRole to) {
    assertEquals(to, EnumCycle.next(from));
    assertEquals(from, EnumCycle.previous(to));
  }
}
