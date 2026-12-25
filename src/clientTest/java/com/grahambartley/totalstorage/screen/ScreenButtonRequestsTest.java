package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.shared.config.client.api.SyncedSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

class ScreenButtonRequestsTest {
  private static final int SYNC_ID = 3;

  private MockedStatic<SyncedSettings> server;
  private MockedStatic<ClientSettings> client;

  @BeforeEach
  void startWithNothingHeardFromTheServer() {
    server = mockStatic(SyncedSettings.class);
    client = mockStatic(ClientSettings.class);
    showSortButton(true);
  }

  @AfterEach
  void releaseTheSettings() {
    server.close();
    client.close();
  }

  private void showSortButton(boolean visible) {
    client
        .when(() -> ClientSettings.value(TotalStorageConfig.SORT_BUTTON_VISIBLE))
        .thenReturn(visible);
  }

  private void serverAllows(boolean quickStack, boolean sort) {
    server.when(() -> SyncedSettings.received(TotalStorageConfig.SPEC)).thenReturn(true);
    server
        .when(() -> SyncedSettings.value(TotalStorageConfig.QUICK_STACK_ENABLED))
        .thenReturn(quickStack);
    server
        .when(() -> SyncedSettings.value(TotalStorageConfig.SORT_BUTTON_ENABLED))
        .thenReturn(sort);
  }

  @Test
  void aServerWithoutTheModIsOfferedNeitherButtonAndSentNothing() {
    assertFalse(ScreenButtonRequests.isQuickStackOffered());
    assertFalse(ScreenButtonRequests.isSortAvailable());
    assertFalse(ScreenButtonRequests.isSortOffered());
    assertFalse(ScreenButtonRequests.sendSort(SYNC_ID));
  }

  @Test
  void theSortButtonKeepsItsPlaceUntilTheServerHasSaidWhetherItIsAllowed() {
    assertTrue(ScreenButtonRequests.maySortBeOffered());
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void quickStackStaysOnShowWhenTheServerTurnsItOffButCannotBePressed(boolean enabled) {
    serverAllows(enabled, true);

    assertTrue(ScreenButtonRequests.isQuickStackOffered());
    assertEquals(enabled, ScreenButtonRequests.isQuickStackAvailable());
  }

  @ParameterizedTest(name = "allowed {0}, shown {1}")
  @CsvSource({
    "true, true, true",
    "true, false, false",
    "false, true, false",
    "false, false, false"
  })
  void sortIsOfferedOnlyWhenTheServerAllowsItAndThePlayerShowsIt(
      boolean allowed, boolean shown, boolean offered) {
    serverAllows(true, allowed);
    showSortButton(shown);

    assertEquals(offered, ScreenButtonRequests.isSortOffered());
    assertEquals(offered, ScreenButtonRequests.maySortBeOffered());
    assertEquals(allowed, ScreenButtonRequests.isSortAvailable());
  }

  @Test
  void sortingIsNotSentToAServerThatTurnedItOff() {
    serverAllows(true, false);

    assertFalse(ScreenButtonRequests.sendSort(SYNC_ID));
  }
}
