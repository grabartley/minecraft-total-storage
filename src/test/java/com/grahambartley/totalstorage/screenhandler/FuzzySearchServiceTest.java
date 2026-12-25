package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.filter.FuzzySearchAttachment;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class FuzzySearchServiceTest {
  private final TerminalListingService listings = mock(TerminalListingService.class);
  private final TerminalTagPanelService panels = mock(TerminalTagPanelService.class);
  private final FuzzySearchService choices = new FuzzySearchService(listings, panels);

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void noPlayerHasNothingToChoose(boolean wanted) {
    assertFalse(choices.choose(null, wanted));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void aNewChoiceIsKeptAndBothOpenViewsAreSentAgain(boolean wanted) {
    final ServerPlayerEntity player = playerWhoChose(!wanted);

    assertTrue(choices.choose(player, wanted));

    verify(player).setAttached(FuzzySearchAttachment.TYPE, wanted);
    verify(listings).refresh(player);
    verify(panels).refresh(player);
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void choosingWhatIsAlreadyKeptSendsNothing(boolean wanted) {
    assertFalse(choices.choose(playerWhoChose(wanted), wanted));

    verifyNoInteractions(listings, panels);
  }

  private static ServerPlayerEntity playerWhoChose(boolean on) {
    final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
    OpenTerminalScreen.fuzzySearch(player, on);
    return player;
  }

  @Test
  void theServiceNeedsSomewhereToSendTheNewResults() {
    assertThrows(
        NullPointerException.class,
        () -> new FuzzySearchService(null, new TerminalTagPanelService()));
    assertThrows(
        NullPointerException.class,
        () -> new FuzzySearchService(new TerminalListingService(), null));
  }
}
