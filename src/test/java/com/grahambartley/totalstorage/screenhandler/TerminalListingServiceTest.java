package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.filter.TagCombinationMode;
import com.grahambartley.totalstorage.listing.ListingPage;
import com.grahambartley.totalstorage.listing.ListingRequestOutcome;
import com.grahambartley.totalstorage.listing.ListingStatus;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.network.ListingPayload;
import com.grahambartley.totalstorage.network.ListingRequestPayload;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;

@ExtendWith(MinecraftBootstrap.class)
class TerminalListingServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalListingService listings = new TerminalListingService();
  private TerminalScreenHandler screen;

  @BeforeEach
  void openAStockedTerminal() {
    screen = OpenTerminalScreen.shownTo(placed.owner());
    OpenTerminalScreen.stock(
        placed,
        ItemVariant.of(Items.COBBLESTONE),
        ItemVariant.of(Items.DIAMOND),
        ItemVariant.of(Items.DIAMOND_PICKAXE));
    placed.configure(
        settings ->
            settings.withTags(
                settings
                    .tags()
                    .withCustomTag("castle")
                    .withItem("castle", "minecraft:cobblestone")
                    .withCustomTag("empty")));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  static List<Arguments> searches() {
    return List.of(
        Arguments.of(
            "", Set.of(), List.of(Items.COBBLESTONE, Items.DIAMOND, Items.DIAMOND_PICKAXE)),
        Arguments.of("diamond", Set.of(), List.of(Items.DIAMOND, Items.DIAMOND_PICKAXE)),
        Arguments.of("", Set.of("castle"), List.of(Items.COBBLESTONE)),
        Arguments.of("diamond", Set.of("castle"), List.of()),
        Arguments.of("", Set.of("empty"), List.of()));
  }

  @ParameterizedTest
  @MethodSource("searches")
  void theSearchAndTheNetworksOwnTagsNarrowThePageTogether(
      String search, Set<String> tags, List<Item> expected) {
    listings.request(placed.owner(), asking(PlacedTerminal.SYNC_ID, search, tags));

    assertEquals(expected, itemsOf(sentToTheOwner().page()));
    assertEquals(PlacedTerminal.SYNC_ID, sentToTheOwner().syncId());
  }

  @Test
  void lettersInOrderFindAnItemOnlyForAPlayerWhoTurnedFuzzySearchOn() {
    listings.request(placed.owner(), asking(PlacedTerminal.SYNC_ID, "dpick", Set.of()));

    assertEquals(List.of(), itemsOf(listings.pageFor(placed.owner(), screen)));

    OpenTerminalScreen.fuzzySearch(placed.owner(), true);

    assertEquals(List.of(Items.DIAMOND_PICKAXE), itemsOf(listings.pageFor(placed.owner(), screen)));
  }

  @Test
  void aTerminalRunningNoNetworkAnswersWithAnOfflinePageRatherThanSilence() {
    placed.stopNetwork();

    ListingRequestOutcome outcome =
        listings.request(placed.owner(), asking(PlacedTerminal.SYNC_ID, "", Set.of()));

    assertTrue(outcome.wasAnswered());
    assertEquals(ListingStatus.OFFLINE, sentToTheOwner().page().status());
    assertTrue(sentToTheOwner().page().isEmpty());
  }

  @Test
  void aRequestNamingAScreenThePlayerDoesNotHaveOpenIsRefused() {
    ListingRequestOutcome outcome =
        listings.request(placed.owner(), asking(PlacedTerminal.SYNC_ID + 1, "", Set.of()));

    assertFalse(outcome.wasAnswered());
    assertFalse(screen.listing().hasWindow());
    assertNothingSent();
  }

  @Test
  void everyAnswerIsStampedNewerThanTheOneBeforeIt() {
    long first = listings.pageFor(placed.owner(), screen).revision();
    long second = listings.pageFor(placed.owner(), screen).revision();

    assertTrue(second > first);
  }

  @Test
  void onlyAChangedSearchIsWorthRecountingTheTagsFor() {
    assertTrue(movesTheSearch("iron"));
    assertFalse(movesTheSearch("iron"));
    assertTrue(movesTheSearch("gold"));
  }

  @Test
  void aScreenThatHasAskedForNothingIsNotPushedTo() {
    assertFalse(listings.refresh(placed.owner()));
    assertNothingSent();

    screen.listing().requested(new ListingWindow(0, 10), null);

    assertTrue(listings.refresh(placed.owner()));
    assertEquals(3, sentToTheOwner().page().size());
  }

  private boolean movesTheSearch(String search) {
    return listings
        .request(placed.owner(), asking(PlacedTerminal.SYNC_ID, search, Set.of()))
        .movedTheSearch();
  }

  private static ListingRequestPayload asking(int syncId, String search, Set<String> tags) {
    return new ListingRequestPayload(syncId, 0, 10, search, TagCombinationMode.DEFAULT, tags);
  }

  private static List<Item> itemsOf(ListingPage<ItemVariant> page) {
    return page.rows().stream().map(row -> row.variant().getItem()).toList();
  }

  private ListingPayload sentToTheOwner() {
    ArgumentCaptor<CustomPayload> sent = ArgumentCaptor.forClass(CustomPayload.class);
    placed.packets().verify(() -> ServerPlayNetworking.send(eq(placed.owner()), sent.capture()));
    return (ListingPayload) sent.getValue();
  }

  private void assertNothingSent() {
    placed
        .packets()
        .verify(() -> ServerPlayNetworking.send(any(), any(CustomPayload.class)), never());
  }
}
