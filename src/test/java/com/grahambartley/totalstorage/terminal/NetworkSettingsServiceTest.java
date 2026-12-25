package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.storage.ContainerRole;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkSettingsServiceTest {
  private static final ListingWindow FIRST_PAGE = new ListingWindow(0, 8);
  private static final ContainerRoleEntry GENERAL =
      row(PlacedTerminal.CONTAINER, ContainerRole.GENERAL, 5);
  private static final ContainerRoleEntry EXCLUDED =
      row(PlacedTerminal.OTHER_CONTAINER, ContainerRole.EXCLUDED, 27);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final ContainerRoleService roles = mock(ContainerRoleService.class);
  private final NetworkSettingsService settings = new NetworkSettingsService(roles);

  @BeforeEach
  void reachTwoContainers() {
    when(roles.containers(placed.world(), PlacedTerminal.TERMINAL))
        .thenReturn(List.of(GENERAL, EXCLUDED));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void everyContainerIsListedWithItsRoleAndOnlyTheWritableOneIsRoom() {
    NetworkSettingsView view = viewFor(placed.owner(), FIRST_PAGE);

    assertEquals(List.of(GENERAL, EXCLUDED), view.containers());
    assertEquals(new NetworkCapacity(5, 27), view.capacity());
  }

  @Test
  void aNetworkReachingNothingReportsNoCapacityRatherThanBeingFull() {
    when(roles.containers(placed.world(), PlacedTerminal.TERMINAL)).thenReturn(List.of());

    NetworkCapacity capacity = viewFor(placed.owner(), FIRST_PAGE).capacity();

    assertTrue(capacity.isUnknown());
    assertFalse(capacity.isFull());
  }

  @Test
  void aWindowNarrowsTheRowsWithoutNarrowingTheTotal() {
    NetworkSettingsView view = viewFor(placed.owner(), new ListingWindow(1, 1));

    assertEquals(List.of(EXCLUDED), view.containers());
    assertEquals(1, view.containerOffset());
    assertEquals(2, view.containerTotal());
  }

  @Test
  void aPanelOpenedOnOneContainerIsSentThatRowAlone() {
    NetworkSettingsView view =
        settings.viewFor(
            placed.owner(),
            PlacedTerminal.TERMINAL,
            FIRST_PAGE,
            Optional.of(PlacedTerminal.OTHER_CONTAINER));

    assertEquals(List.of(EXCLUDED), view.containers());
  }

  @Test
  void onlyWhoeverMayAdministerIsToldSoAndShownWhoIsTrusted() {
    NetworkSettingsView owners = viewFor(placed.owner(), FIRST_PAGE);
    NetworkSettingsView guests = viewFor(placed.guest(), FIRST_PAGE);

    assertTrue(owners.mayAdminister());
    assertEquals(List.of("Guest"), owners.trusted());
    assertFalse(guests.mayAdminister());
    assertEquals(List.of(), guests.trusted());
  }

  @ParameterizedTest
  @EnumSource(TerminalAccessMode.class)
  void theAccessModeShownIsTheOneTheTerminalIsIn(TerminalAccessMode mode) {
    placed.configure(before -> before.withAccessMode(mode));

    assertEquals(mode, viewFor(placed.owner(), FIRST_PAGE).accessMode());
  }

  @Test
  void anUnpoweredTerminalSaysSoRatherThanLookingEmpty() {
    assertTrue(viewFor(placed.owner(), FIRST_PAGE).powered());

    placed.powered(false);

    assertFalse(viewFor(placed.owner(), FIRST_PAGE).powered());
  }

  @Test
  void theRadiusShownIsTheChosenOneBesideWhatTheServerAllows() {
    placed.serverMaximum(4);

    NetworkSettingsView view = viewFor(placed.owner(), FIRST_PAGE);

    assertEquals(8, view.radius());
    assertEquals(4, view.effectiveRadius());
    assertEquals(4, view.maxRadius());
  }

  @Test
  void aPositionHoldingNoTerminalIsNotAnswered() {
    assertEquals(
        NetworkSettingsView.pending(),
        settings.viewFor(placed.owner(), PlacedTerminal.NO_TERMINAL, FIRST_PAGE));
  }

  private NetworkSettingsView viewFor(ServerPlayerEntity player, ListingWindow page) {
    return settings.viewFor(player, PlacedTerminal.TERMINAL, page);
  }

  private static ContainerRoleEntry row(BlockPos container, ContainerRole role, int used) {
    return new ContainerRoleEntry(
        container, "", role, List.of(), Optional.empty(), 1, 64L, used, 27, 1.0);
  }
}
