package com.grahambartley.totalstorage.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ContainerRoleTest {
  @ParameterizedTest
  @EnumSource(ContainerRole.class)
  void everyRoleReadsBackFromItsId(ContainerRole role) {
    assertEquals(Optional.of(role), ContainerRole.fromId(role.id()));
  }

  @ParameterizedTest(name = "{0} is {1}")
  @CsvSource({"general, GENERAL", "FILTERED, FILTERED", "' excluded ', EXCLUDED"})
  void anIdIsReadWhateverItsCaseAndSurroundingSpace(String id, ContainerRole role) {
    assertEquals(Optional.of(role), ContainerRole.fromId(id));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "readonly", "general-purpose"})
  void anUnrecognisedIdIsNoRole(String id) {
    assertEquals(Optional.empty(), ContainerRole.fromId(id));
  }
}
