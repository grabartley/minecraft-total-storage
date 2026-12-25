package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TrustEditOutcome;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.network.ContainerFilterEditPayload;
import com.grahambartley.totalstorage.network.ContainerHighlightPayload;
import com.grahambartley.totalstorage.network.ContainerLocatePayload;
import com.grahambartley.totalstorage.network.ContainerNameEditPayload;
import com.grahambartley.totalstorage.network.ContainerRoleEditPayload;
import com.grahambartley.totalstorage.network.TerminalAccessEditPayload;
import com.grahambartley.totalstorage.network.TerminalActionPayload;
import com.grahambartley.totalstorage.network.TerminalRadiusEditPayload;
import com.grahambartley.totalstorage.network.TerminalTrustEditPayload;
import com.grahambartley.totalstorage.network.TerminalTrustReplyPayload;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerHighlightService;
import com.grahambartley.totalstorage.terminal.HighlightedContainer;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.grahambartley.totalstorage.terminal.TerminalAction;
import com.grahambartley.totalstorage.terminal.TerminalMessages;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class TerminalSettingsEditsTest {
  private static final int ANOTHER_SCREEN = PlacedTerminal.SYNC_ID + 1;

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalSettingsService panels = mock(TerminalSettingsService.class);
  private final TerminalSettingsEdits edits = new TerminalSettingsEdits(panels);

  @BeforeEach
  void filterTheContainer() {
    placed.configure(
        settings -> settings.withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.FILTERED));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  enum Edit {
    RADIUS(
        (edits, player, screen) ->
            edits.setRadius(player, new TerminalRadiusEditPayload(screen, 5)),
        TerminalSettings::radius,
        5),
    ACCESS_MODE(
        (edits, player, screen) ->
            edits.setAccessMode(
                player, new TerminalAccessEditPayload(screen, TerminalAccessMode.OPEN)),
        TerminalSettings::accessMode,
        TerminalAccessMode.OPEN),
    UNTRUST(
        (edits, player, screen) ->
            edits
                .setTrust(player, new TerminalTrustEditPayload(screen, "Guest", false))
                .changedTheList(),
        TerminalSettings::trusted,
        Set.of()),
    ROLE(
        (edits, player, screen) ->
            edits.setRole(
                player,
                new ContainerRoleEditPayload(
                    screen, PlacedTerminal.CONTAINER, ContainerRole.EXCLUDED)),
        settings -> settings.roleFor(PlacedTerminal.CONTAINER),
        ContainerRole.EXCLUDED),
    NAME(
        (edits, player, screen) ->
            edits.setName(
                player, new ContainerNameEditPayload(screen, PlacedTerminal.CONTAINER, "Ores")),
        settings -> settings.nameFor(PlacedTerminal.CONTAINER),
        "Ores"),
    FILTER(
        (edits, player, screen) ->
            edits.setFilterTag(
                player,
                new ContainerFilterEditPayload(screen, PlacedTerminal.CONTAINER, "wood", true)),
        settings -> Set.copyOf(settings.filterFor(PlacedTerminal.CONTAINER).tagIds()),
        Set.of("wood")),
    RESCAN(
        (edits, player, screen) ->
            edits.act(player, new TerminalActionPayload(screen, TerminalAction.RESCAN)),
        TerminalSettings::radius,
        8);

    private final Request request;
    private final Function<TerminalSettings, Object> changed;
    private final Object expected;

    Edit(Request request, Function<TerminalSettings, Object> changed, Object expected) {
      this.request = request;
      this.changed = changed;
      this.expected = expected;
    }

    boolean by(TerminalSettingsEdits edits, ServerPlayerEntity player, int screen) {
      return request.send(edits, player, screen);
    }
  }

  @FunctionalInterface
  interface Request {
    boolean send(TerminalSettingsEdits edits, ServerPlayerEntity player, int screen);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(Edit.class)
  void theOwnerChangesTheTerminalAndEveryOpenPanelIsRefreshed(Edit edit) {
    placed.opens(placed.owner());
    final ServerPlayerEntity operator = placed.operator();
    placed.opens(operator);

    assertTrue(edit.by(edits, placed.owner(), PlacedTerminal.SYNC_ID));

    assertEquals(edit.expected, edit.changed.apply(placed.settings()));
    verify(panels).refresh(placed.owner());
    verify(panels).refresh(operator);
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(Edit.class)
  void aGuestIsRefusedAndTheirPanelPutBack(Edit edit) {
    placed.opens(placed.guest());

    assertFalse(edit.by(edits, placed.guest(), PlacedTerminal.SYNC_ID));

    assertNothingHappened();
    verify(placed.guest()).sendMessage(TerminalMessages.notYours(), true);
    verify(panels).refresh(placed.guest());
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(Edit.class)
  void aStrangerWithAScreenStillOpenIsIgnored(Edit edit) {
    placed.opens(placed.stranger());

    assertFalse(edit.by(edits, placed.stranger(), PlacedTerminal.SYNC_ID));

    assertNothingHappened();
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(Edit.class)
  void anEditNamingAnotherScreenIsIgnored(Edit edit) {
    placed.opens(placed.owner());

    assertFalse(edit.by(edits, placed.owner(), ANOTHER_SCREEN));

    assertNothingHappened();
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(Edit.class)
  void aCardReachesNothingButItsOwnContainer(Edit edit) {
    placed.opensCardOn(PlacedTerminal.OTHER_CONTAINER, placed.owner());

    assertFalse(edit.by(edits, placed.owner(), PlacedTerminal.SYNC_ID));

    assertNothingHappened();
  }

  @ParameterizedTest(name = "{0}")
  @EnumSource(
      value = Edit.class,
      names = {"ROLE", "NAME", "FILTER"})
  void aCardChangesItsOwnContainer(Edit edit) {
    placed.opensCardOn(PlacedTerminal.CONTAINER, placed.owner());

    assertTrue(edit.by(edits, placed.owner(), PlacedTerminal.SYNC_ID));

    assertEquals(edit.expected, edit.changed.apply(placed.settings()));
  }

  @Test
  void aContainerOutOfReachIsRefusedAndThePanelPutBack() {
    placed.opens(placed.owner());

    assertFalse(
        edits.setRole(
            placed.owner(),
            new ContainerRoleEditPayload(
                PlacedTerminal.SYNC_ID, PlacedTerminal.OUT_OF_REACH, ContainerRole.EXCLUDED)));

    assertNothingHappened();
    verify(placed.owner()).sendMessage(TerminalMessages.containerNotInNetwork(), true);
    verify(panels).refresh(placed.owner());
  }

  @ParameterizedTest(name = "trusting {0} is answered {1}")
  @CsvSource({"Stranger, ADDED", "Guest, ALREADY_TRUSTED", "Nobody, UNKNOWN_PLAYER"})
  void theOwnerIsToldHowTheirTrustEditWent(String name, TrustEditOutcome expected) {
    placed.opens(placed.owner());
    placed
        .packets()
        .when(() -> ServerPlayNetworking.canSend(placed.owner(), TerminalTrustReplyPayload.ID))
        .thenReturn(true);

    assertEquals(
        expected,
        edits.setTrust(
            placed.owner(), new TerminalTrustEditPayload(PlacedTerminal.SYNC_ID, name, true)));

    assertSent(
        placed.owner(), new TerminalTrustReplyPayload(PlacedTerminal.SYNC_ID, name, expected));
    assertEquals(
        expected == TrustEditOutcome.ADDED,
        placed.settings().trusted().contains(placed.stranger().getUuid()));
  }

  @Test
  void aSecondRescanInTheSameTickScansNothing() {
    placed.opens(placed.owner());

    assertTrue(Edit.RESCAN.by(edits, placed.owner(), PlacedTerminal.SYNC_ID));
    assertFalse(Edit.RESCAN.by(edits, placed.owner(), PlacedTerminal.SYNC_ID));

    placed.assertScans(1);
  }

  @Test
  void aGuestCanOutlineEveryContainerTheTerminalHolds() {
    placed.opens(placed.guest());

    assertTrue(highlight(placed.guest(), PlacedTerminal.SYNC_ID));

    assertSent(
        placed.guest(),
        ContainerHighlightPayload.ofNetwork(
            ContainerHighlightService.TICKS,
            List.of(
                new HighlightedContainer(PlacedTerminal.CONTAINER, ContainerRole.FILTERED),
                new HighlightedContainer(PlacedTerminal.OTHER_CONTAINER, ContainerRole.GENERAL))));
  }

  @Test
  void aGuestCanOutlineOneContainer() {
    placed.opens(placed.guest());

    assertTrue(
        edits.locate(
            placed.guest(),
            new ContainerLocatePayload(PlacedTerminal.SYNC_ID, PlacedTerminal.CONTAINER)));

    assertSent(
        placed.guest(),
        ContainerHighlightService.locatedPayload(
            new HighlightedContainer(PlacedTerminal.CONTAINER, ContainerRole.FILTERED)));
    placed.assertNothingWritten();
  }

  @Test
  void aContainerOutOfReachCannotBeOutlined() {
    placed.opens(placed.guest());

    assertFalse(
        edits.locate(
            placed.guest(),
            new ContainerLocatePayload(PlacedTerminal.SYNC_ID, PlacedTerminal.OUT_OF_REACH)));

    verify(placed.guest()).sendMessage(TerminalMessages.containerNotInNetwork(), true);
    assertNothingSent();
  }

  static Stream<Arguments> screensThatOutlineNothing() {
    return Stream.of(
        Arguments.of("a guest naming another screen", guest(), ANOTHER_SCREEN),
        Arguments.of("a stranger", stranger(), PlacedTerminal.SYNC_ID));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screensThatOutlineNothing")
  void aRequestFromAScreenThePlayerMayNotUseOutlinesNothing(
      String label, Function<PlacedTerminal, ServerPlayerEntity> asking, int screen) {
    final ServerPlayerEntity player = asking.apply(placed);
    placed.opens(player);

    assertFalse(highlight(player, screen));
    assertFalse(edits.locate(player, new ContainerLocatePayload(screen, PlacedTerminal.CONTAINER)));

    assertNothingSent();
  }

  private boolean highlight(ServerPlayerEntity player, int screen) {
    return edits.act(player, new TerminalActionPayload(screen, TerminalAction.HIGHLIGHT));
  }

  private void assertNothingHappened() {
    placed.assertNothingWritten();
    placed.assertScans(0);
    assertNothingSent();
  }

  private void assertSent(ServerPlayerEntity player, CustomPayload payload) {
    placed.packets().verify(() -> ServerPlayNetworking.send(player, payload));
  }

  private void assertNothingSent() {
    placed.packets().verify(() -> ServerPlayNetworking.send(any(), any()), never());
  }

  private static Function<PlacedTerminal, ServerPlayerEntity> guest() {
    return PlacedTerminal::guest;
  }

  private static Function<PlacedTerminal, ServerPlayerEntity> stranger() {
    return PlacedTerminal::stranger;
  }
}
