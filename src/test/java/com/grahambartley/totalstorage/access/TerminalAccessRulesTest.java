package com.grahambartley.totalstorage.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

class TerminalAccessRulesTest {
  private static final UUID OWNER = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
  private static final UUID FRIEND = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
  private static final UUID STRANGER = UUID.fromString("00000000-0000-0000-0000-0000000000c3");

  @DisplayName("the owner is let in whatever mode the terminal is set to")
  @ParameterizedTest(name = "{0} access")
  @EnumSource(TerminalAccessMode.class)
  void theOwnerIsAlwaysLetIn(TerminalAccessMode mode) {
    TerminalSettings settings = owned().withAccessMode(mode);

    TerminalAccess decision = TerminalAccessRules.decide(settings, OWNER, false);

    assertTrue(decision.allowed());
    assertFalse(decision.viaOperator());
  }

  @DisplayName("an owner-locked terminal refuses everybody but its owner")
  @ParameterizedTest(name = "{0}")
  @CsvSource({"00000000-0000-0000-0000-0000000000b2", "00000000-0000-0000-0000-0000000000c3"})
  void anOwnerLockedTerminalRefusesEverybodyElse(String player) {
    TerminalSettings settings =
        owned().withAccessMode(TerminalAccessMode.OWNER).withTrusted(FRIEND);

    assertEquals(
        TerminalAccess.DENIED,
        TerminalAccessRules.decide(settings, UUID.fromString(player), false));
  }

  @Test
  void aTrustedTerminalLetsInTheTrustListAndNobodyElse() {
    TerminalSettings settings =
        owned().withAccessMode(TerminalAccessMode.TRUSTED).withTrusted(FRIEND);

    assertEquals(TerminalAccess.TRUSTED, TerminalAccessRules.decide(settings, FRIEND, false));
    assertEquals(TerminalAccess.DENIED, TerminalAccessRules.decide(settings, STRANGER, false));
  }

  @DisplayName("an open terminal refuses nobody")
  @ParameterizedTest(name = "{0}")
  @CsvSource({
    "00000000-0000-0000-0000-0000000000a1",
    "00000000-0000-0000-0000-0000000000b2",
    "00000000-0000-0000-0000-0000000000c3"
  })
  void anOpenTerminalLetsAnybodyIn(String player) {
    TerminalSettings settings = owned().withAccessMode(TerminalAccessMode.OPEN);

    assertTrue(TerminalAccessRules.decide(settings, UUID.fromString(player), false).allowed());
  }

  @DisplayName("an operator reaches past a lock, and it is reported as a bypass")
  @ParameterizedTest(name = "{0} access")
  @EnumSource(
      value = TerminalAccessMode.class,
      names = {"OWNER", "TRUSTED"})
  void anOperatorReachesPastALockAsABypass(TerminalAccessMode mode) {
    TerminalSettings settings = owned().withAccessMode(mode);

    assertEquals(TerminalAccess.OPERATOR, TerminalAccessRules.decide(settings, STRANGER, true));
  }

  @Test
  void anOperatorWhoOwnsTheTerminalIsNotTreatedAsABypass() {
    TerminalSettings settings = owned().withAccessMode(TerminalAccessMode.OWNER);

    assertEquals(TerminalAccess.OWNER, TerminalAccessRules.decide(settings, OWNER, true));
  }

  @Test
  void anOperatorOnTheTrustListIsNotTreatedAsABypass() {
    TerminalSettings settings =
        owned().withAccessMode(TerminalAccessMode.TRUSTED).withTrusted(FRIEND);

    assertEquals(TerminalAccess.TRUSTED, TerminalAccessRules.decide(settings, FRIEND, true));
  }

  @DisplayName("a terminal nobody owns has nobody to lock out")
  @ParameterizedTest(name = "{0} access")
  @EnumSource(TerminalAccessMode.class)
  void anUnownedTerminalLetsAnybodyIn(TerminalAccessMode mode) {
    TerminalSettings settings = TerminalSettings.defaults().withAccessMode(mode);

    assertTrue(TerminalAccessRules.decide(settings, STRANGER, false).allowed());
  }

  @Test
  void nothingIsDecidedWithoutSettingsOrAPlayer() {
    assertEquals(TerminalAccess.DENIED, TerminalAccessRules.decide(null, OWNER, true));
    assertEquals(TerminalAccess.DENIED, TerminalAccessRules.decide(owned(), null, true));
  }

  private static TerminalSettings owned() {
    return TerminalSettings.defaults().withOwner(OWNER);
  }

  static Stream<Arguments> administrators() {
    final TerminalSettings open = owned().withAccessMode(TerminalAccessMode.OPEN);
    final TerminalSettings trusting =
        owned().withAccessMode(TerminalAccessMode.TRUSTED).withTrusted(FRIEND);
    final TerminalSettings unowned = TerminalSettings.defaults();
    return Stream.of(
        Arguments.of("the owner", owned(), OWNER, false, true),
        Arguments.of("a stranger", owned(), STRANGER, false, false),
        Arguments.of("an operator", owned(), STRANGER, true, true),
        Arguments.of("a trusted player", trusting, FRIEND, false, false),
        Arguments.of("a stranger at an open terminal", open, STRANGER, false, false),
        Arguments.of("a player at a terminal nobody owns", unowned, STRANGER, false, false),
        Arguments.of("an operator at a terminal nobody owns", unowned, STRANGER, true, true),
        Arguments.of("the console", owned(), null, true, true),
        Arguments.of("nobody", owned(), null, false, false),
        Arguments.of("the console where there is no terminal", null, null, true, false));
  }

  @ParameterizedTest(name = "{0}: {4}")
  @MethodSource("administrators")
  void onlyTheOwnerAndOperatorsMayConfigureATerminal(
      String label, TerminalSettings settings, UUID player, boolean operator, boolean allowed) {
    assertEquals(allowed, TerminalAccessRules.mayAdminister(settings, player, operator));
  }
}
