package com.grahambartley.totalstorage.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.TerminalMessages;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalAccessServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalViewers viewers = new TerminalViewers();
  private final TerminalAccessService access = new TerminalAccessService(viewers);

  @AfterEach
  void close() {
    placed.close();
  }

  static Stream<Arguments> visitors() {
    return Stream.of(
        visitor("the owner", PlacedTerminal::owner, TerminalAccess.OWNER),
        visitor("a trusted guest", PlacedTerminal::guest, TerminalAccess.TRUSTED),
        visitor("an operator", PlacedTerminal::operator, TerminalAccess.OPERATOR),
        visitor("a stranger", PlacedTerminal::stranger, TerminalAccess.DENIED),
        visitor("nobody at all", placed -> null, TerminalAccess.DENIED));
  }

  @ParameterizedTest(name = "{0} gives {2}")
  @MethodSource("visitors")
  void whoeverOpensATerminalIsJudgedByItsStoredSettings(
      String label, Function<PlacedTerminal, ServerPlayerEntity> visitor, TerminalAccess expected) {
    assertEquals(
        expected, access.open(placed.world(), PlacedTerminal.TERMINAL, visitor.apply(placed)));
  }

  @Test
  void aPlaceWithNoTerminalRefusesEvenAnOperator() {
    assertEquals(
        TerminalAccess.DENIED,
        access.decide(placed.world(), PlacedTerminal.NO_TERMINAL, placed.operator()));
  }

  @Test
  void theServerDefaultOpensNoTerminalAlreadyConfigured() {
    placed.defaultAccessMode(TerminalAccessMode.OPEN);

    assertEquals(
        TerminalAccess.DENIED,
        access.decide(placed.world(), PlacedTerminal.TERMINAL, placed.stranger()));
  }

  @Test
  void aLockClosesTheScreenOfWhoeverItShutsOutAndOfNobodyElse() {
    viewers.opened(PlacedTerminal.ADDRESS, placed.owner().getUuid());
    viewers.opened(PlacedTerminal.ADDRESS, placed.guest().getUuid());
    placed.configure(settings -> settings.withAccessMode(TerminalAccessMode.OWNER));

    access.revokeLostAccess(placed.world(), PlacedTerminal.TERMINAL);

    verify(placed.guest()).closeHandledScreen();
    verify(placed.guest()).sendMessage(TerminalMessages.accessRevoked(), true);
    verify(placed.owner(), never()).closeHandledScreen();
    verify(placed.owner(), never()).sendMessage(any(Text.class), anyBoolean());
    assertEquals(Set.of(placed.owner().getUuid()), viewers.viewing(PlacedTerminal.ADDRESS));
  }

  @Test
  void aViewerWhoHasLeftTheServerIsForgotten() {
    viewers.opened(PlacedTerminal.ADDRESS, placed.guest().getUuid());
    when(placed.server().getPlayerManager().getPlayer(placed.guest().getUuid())).thenReturn(null);

    access.revokeLostAccess(placed.world(), PlacedTerminal.TERMINAL);

    assertEquals(Set.of(), viewers.viewing(PlacedTerminal.ADDRESS));
  }

  private static Arguments visitor(
      String label, Function<PlacedTerminal, ServerPlayerEntity> visitor, TerminalAccess expected) {
    return Arguments.of(label, visitor, expected);
  }
}
