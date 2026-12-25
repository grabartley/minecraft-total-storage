package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.filter.SearchQuery;
import com.grahambartley.totalstorage.listing.ListingWindow;
import com.grahambartley.totalstorage.network.TagEditPayload;
import com.grahambartley.totalstorage.tag.TagEditOutcome;
import com.grahambartley.totalstorage.tag.TagEditResult;
import com.grahambartley.totalstorage.terminal.NetworkTagEditor;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

@ExtendWith(MinecraftBootstrap.class)
class TerminalTagEditsTest {
  private static final int SYNC_ID = PlacedTerminal.SYNC_ID;
  private static final TagEditResult CHANGED = TagEditResult.changed(1);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final TerminalTagPanelService panels = mock(TerminalTagPanelService.class);
  private final TerminalListingService listings = mock(TerminalListingService.class);
  private final NetworkTagEditor tags = mock(NetworkTagEditor.class);
  private final TerminalTagEdits edits = new TerminalTagEdits(panels, listings, tags);
  private final TerminalCaller owner = TerminalCaller.of(placed.owner());
  private TerminalScreenHandler screen;

  @BeforeEach
  void open() {
    screen = OpenTerminalScreen.shownTo(placed.owner());
    OpenTerminalScreen.shownTo(placed.guest());
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void everyActionReachesTheEditItAsksFor() {
    when(tags.create(placed.world(), PlacedTerminal.TERMINAL, owner, "Castle")).thenReturn(CHANGED);
    when(tags.rename(placed.world(), PlacedTerminal.TERMINAL, owner, "castle", "Keep"))
        .thenReturn(CHANGED);
    when(tags.delete(placed.world(), PlacedTerminal.TERMINAL, owner, "castle")).thenReturn(CHANGED);

    assertTrue(edits.edit(placed.owner(), TagEditPayload.create(SYNC_ID, "Castle")));
    assertTrue(edits.edit(placed.owner(), TagEditPayload.rename(SYNC_ID, "castle", "Keep")));
    assertTrue(edits.edit(placed.owner(), TagEditPayload.delete(SYNC_ID, "castle")));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void anItemIsAssignedOrTakenOffAsAsked(boolean assigned) {
    when(tags.assign(
            placed.world(),
            PlacedTerminal.TERMINAL,
            owner,
            "castle",
            "minecraft:diamond",
            assigned))
        .thenReturn(CHANGED);

    assertTrue(
        edits.edit(
            placed.owner(),
            TagEditPayload.assign(SYNC_ID, "castle", ItemVariant.of(Items.DIAMOND), assigned)));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void taggingEverythingMatchingUsesTheOpenSearchAndThePlayersFuzzyChoice(boolean fuzzy) {
    ItemFilter searched = ItemFilter.ofQuery(SearchQuery.parse("dmnd"));
    screen.listing().requested(ListingWindow.EMPTY, searched);
    OpenTerminalScreen.fuzzySearch(placed.owner(), fuzzy);
    when(tags.assignMatching(any(), any(), any(), any(), any(), any())).thenReturn(CHANGED);

    edits.edit(placed.owner(), TagEditPayload.assignMatching(SYNC_ID, "castle"));

    verify(tags)
        .assignMatching(
            eq(placed.world()),
            eq(PlacedTerminal.TERMINAL),
            eq(owner),
            eq("castle"),
            eq(searched.withFuzzy(fuzzy)),
            any());
  }

  @Test
  void taggingEverythingMatchingIsPacedLikeEveryOtherWholeNetworkWalk() {
    when(tags.assignMatching(any(), any(), any(), any(), any(), any())).thenReturn(CHANGED);
    edits.edit(placed.owner(), TagEditPayload.assignMatching(SYNC_ID, "castle"));
    ArgumentCaptor<BooleanSupplier> pacing = ArgumentCaptor.forClass(BooleanSupplier.class);
    verify(tags).assignMatching(any(), any(), any(), any(), any(), pacing.capture());

    assertTrue(pacing.getValue().getAsBoolean());
    assertFalse(pacing.getValue().getAsBoolean());
  }

  @Test
  void aChangeIsSentToEveryoneLookingAtTheTerminal() {
    when(tags.create(any(), any(), any(), any())).thenReturn(CHANGED);

    edits.edit(placed.owner(), TagEditPayload.create(SYNC_ID, "Castle"));

    verify(panels).refresh(placed.owner());
    verify(panels).refresh(placed.guest());
    verify(listings).refresh(placed.owner());
    verify(listings).refresh(placed.guest());
  }

  @ParameterizedTest
  @EnumSource(value = TagEditOutcome.class, names = "CHANGED", mode = EnumSource.Mode.EXCLUDE)
  void anEditThatChangedNothingAnswersOnlyWhoeverAsked(TagEditOutcome outcome) {
    when(tags.create(any(), any(), any(), any())).thenReturn(TagEditResult.of(outcome));

    assertFalse(edits.edit(placed.guest(), TagEditPayload.create(SYNC_ID, "Castle")));

    verify(panels).refresh(placed.guest());
    verifyNoMoreInteractions(panels);
    verifyNoInteractions(listings);
  }

  @Test
  void anEditNamingAnotherScreenIsIgnored() {
    assertFalse(edits.edit(placed.owner(), TagEditPayload.create(SYNC_ID + 1, "Castle")));

    verifyNoInteractions(tags, panels, listings);
  }

  @Test
  void aStrangerWhoseScreenIsStillOpenIsIgnored() {
    OpenTerminalScreen.shownTo(placed.stranger());

    assertFalse(edits.edit(placed.stranger(), TagEditPayload.create(SYNC_ID, "Castle")));

    verifyNoInteractions(tags, panels, listings);
  }
}
