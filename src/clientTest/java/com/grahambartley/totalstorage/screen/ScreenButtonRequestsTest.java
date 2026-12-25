package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.config.ClientConfigMirror;
import com.grahambartley.totalstorage.config.ClientPreferences;
import com.grahambartley.totalstorage.config.ClientPreferencesStore;
import com.grahambartley.totalstorage.config.ConfigBuilder;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ScreenButtonRequestsTest {
  private static final int SYNC_ID = 3;

  @TempDir private Path folder;

  @BeforeEach
  @AfterEach
  void startWithNothingHeardFromTheServer() {
    ClientConfigMirror.clear();
    showSortButton(ClientPreferences.DEFAULT_SORT_BUTTON_VISIBLE);
  }

  private void showSortButton(boolean visible) {
    assertTrue(
        ClientPreferencesStore.save(
            folder.resolve("client.json"),
            ClientPreferences.defaults().withSortButtonVisible(visible)));
  }

  private static void serverAllows(boolean quickStack, boolean sort) {
    ClientConfigMirror.accept(
        ConfigBuilder.from(TotalStorageConfig.defaults())
            .quickStackEnabled(quickStack)
            .sortButtonEnabled(sort)
            .build());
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
