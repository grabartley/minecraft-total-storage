package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.filter.SearchQuery;
import com.grahambartley.totalstorage.screenhandler.OpenTerminalScreen;
import com.grahambartley.totalstorage.tag.PresetTag;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkTagViewServiceTest {
  private static final ItemVariant STEAK = ItemVariant.of(Items.COOKED_BEEF);

  private final PlacedTerminal placed = new PlacedTerminal();
  private final NetworkTagViewService views = new NetworkTagViewService();

  @BeforeEach
  void fileSteakAndDiamondsUnderATag() {
    placed.configure(
        settings ->
            settings.withTags(
                settings
                    .tags()
                    .withCustomTag("castle")
                    .withItem("castle", "minecraft:cooked_beef")
                    .withItem("castle", "minecraft:diamond")));
    OpenTerminalScreen.stock(placed, STEAK, ItemVariant.of(Items.DIAMOND));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void everyPresetIsOfferedBesideTheNetworksOwnTags() {
    List<String> expected = new ArrayList<>(PresetTag.all().stream().map(PresetTag::id).toList());
    expected.add("castle");

    NetworkTagView view = viewFor(placed.owner(), "");

    assertEquals(expected, view.tags().stream().map(NetworkTagEntry::id).toList());
    assertEquals(List.of("castle"), view.custom().stream().map(NetworkTagEntry::id).toList());
  }

  @ParameterizedTest
  @CsvSource({"'', 2", "diamond, 1", "emerald, 0"})
  void aSearchNarrowsWhatATagCountsButNeverTheListOrWhatIsFiledUnderIt(
      String search, int matching) {
    NetworkTagView view = viewFor(placed.owner(), search);

    assertEquals(
        List.of(new NetworkTagEntry("castle", "castle", false, 2, matching)), view.custom());
    assertEquals(PresetTag.all().size() + 1, view.tags().size());
  }

  @Test
  void aTagHoldingNothingHereReadsAsEmptyRatherThanMissing() {
    OpenTerminalScreen.stock(placed, ItemVariant.of(Items.COBBLESTONE));

    assertEquals(
        List.of(new NetworkTagEntry("castle", "castle", false, 2, 0)),
        viewFor(placed.owner(), "").custom());
  }

  @Test
  void anItemReportsItsPresetsAsWellAsTheTagsItWasFiledIn() {
    NetworkTagView view =
        views.viewFor(placed.owner(), PlacedTerminal.TERMINAL, Optional.of(STEAK));

    assertEquals(Optional.of(STEAK), view.subject());
    assertEquals(Set.of("castle", PresetTag.FOOD.id()), view.subjectTags());
  }

  @Test
  void onlyWhoeverMayAdministerIsOfferedTagEditing() {
    assertEquals(true, viewFor(placed.owner(), "").mayAdminister());
    assertEquals(true, viewFor(placed.operator(), "").mayAdminister());
    assertEquals(false, viewFor(placed.guest(), "").mayAdminister());
  }

  private NetworkTagView viewFor(ServerPlayerEntity player, String search) {
    return views.viewFor(
        player,
        PlacedTerminal.TERMINAL,
        Optional.empty(),
        ItemFilter.ofQuery(SearchQuery.parse(search)));
  }
}
