package com.grahambartley.totalstorage.access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TerminalCallerTest {
  private static final UUID OWNER = UUID.nameUUIDFromBytes("owner".getBytes());
  private static final UUID FRIEND = UUID.nameUUIDFromBytes("friend".getBytes());
  private static final UUID STRANGER = UUID.nameUUIDFromBytes("stranger".getBytes());
  private static final TerminalSettings TERMINAL =
      TerminalSettings.defaults()
          .withOwner(OWNER)
          .withAccessMode(TerminalAccessMode.TRUSTED)
          .withTrusted(FRIEND);

  static Stream<Arguments> administrators() {
    return Stream.of(
        Arguments.of("the owner", player(OWNER), true),
        Arguments.of("a trusted player", player(FRIEND), false),
        Arguments.of("a stranger", player(STRANGER), false),
        Arguments.of("an operator", operator(), true),
        Arguments.of("the console", TerminalCaller.of(null, true), true),
        Arguments.of("a source with no player or level", TerminalCaller.of(null, false), false),
        Arguments.of("no player", TerminalCaller.of(null), false),
        Arguments.of("a missing player", new TerminalCaller(null, false), false),
        Arguments.of("a missing player with a level", new TerminalCaller(null, true), true));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("administrators")
  void onlyTheOwnerAndWhoeverHasTheLevelMayConfigureATerminal(
      String label, TerminalCaller caller, boolean allowed) {
    assertEquals(allowed, caller.mayAdminister(TERMINAL));
  }

  static Stream<Arguments> visitors() {
    return Stream.of(
        Arguments.of("the owner", player(OWNER), true),
        Arguments.of("a trusted player", player(FRIEND), true),
        Arguments.of("a stranger", player(STRANGER), false),
        Arguments.of("an operator", operator(), true),
        Arguments.of("the console", TerminalCaller.of(null, true), false));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("visitors")
  void aTerminalOpensForItsPlayersButNotForTheConsole(
      String label, TerminalCaller caller, boolean allowed) {
    assertEquals(allowed, caller.mayOpen(TERMINAL));
  }

  static Stream<Arguments> readers() {
    return Stream.of(
        Arguments.of("the owner", player(OWNER), true),
        Arguments.of("a trusted player", player(FRIEND), true),
        Arguments.of("a stranger", player(STRANGER), false),
        Arguments.of("an operator", operator(), true),
        Arguments.of("the console", TerminalCaller.of(null, true), true),
        Arguments.of("a source with no player or level", TerminalCaller.of(null, false), false));
  }

  @ParameterizedTest(name = "{0}: {2}")
  @MethodSource("readers")
  void membershipIsReadByWhoeverMayOpenTheTerminalAndByTheConsole(
      String label, TerminalCaller caller, boolean allowed) {
    assertEquals(allowed, caller.maySeeMembership(TERMINAL));
  }

  private static TerminalCaller player(UUID id) {
    return new TerminalCaller(Optional.of(id), false);
  }

  private static TerminalCaller operator() {
    return new TerminalCaller(Optional.of(STRANGER), true);
  }
}
