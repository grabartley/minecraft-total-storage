package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.filter.SearchQuery;
import com.grahambartley.totalstorage.screenhandler.OpenTerminalScreen;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.tag.TagEditOutcome;
import com.grahambartley.totalstorage.tag.TagEditResult;
import com.grahambartley.totalstorage.tag.TagNameOutcome;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkTagEditorTest {
  private static final String TAG = "castle";
  private static final String COBBLESTONE = "minecraft:cobblestone";
  private static final String DIAMOND = "minecraft:diamond";
  private static final String PRESET = "wood";

  private final PlacedTerminal placed = new PlacedTerminal();
  private final NetworkTagEditor editor = new NetworkTagEditor();

  private enum Edit {
    CREATE,
    RENAME,
    DELETE,
    ASSIGN,
    UNASSIGN,
    ASSIGN_MATCHING
  }

  @BeforeEach
  void fileCobblestoneUnderATag() {
    placed.configure(
        settings ->
            settings.withTags(settings.tags().withCustomTag(TAG).withItem(TAG, COBBLESTONE)));
    OpenTerminalScreen.stock(
        placed, ItemVariant.of(Items.DIAMOND), ItemVariant.of(Items.COBBLESTONE));
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest
  @EnumSource(Edit.class)
  void aGuestWhoMayOpenTheTerminalMayNotEditItsTags(Edit edit) {
    TagEditResult result =
        apply(edit, PlacedTerminal.TERMINAL, TerminalCaller.of(placed.guest()), TAG);

    assertEquals(TagEditOutcome.DENIED, result.outcome());
    placed.assertNothingWritten();
  }

  @ParameterizedTest
  @EnumSource(Edit.class)
  void anEditWhereNoTerminalStandsSaysSo(Edit edit) {
    TagEditResult result = apply(edit, PlacedTerminal.NO_TERMINAL, owner(), TAG);

    assertEquals(TagEditOutcome.NO_TERMINAL, result.outcome());
  }

  @ParameterizedTest
  @EnumSource(value = Edit.class, names = "CREATE", mode = EnumSource.Mode.EXCLUDE)
  void aTagNobodyMadeCannotBeEdited(Edit edit) {
    TagEditResult result = apply(edit, PlacedTerminal.TERMINAL, owner(), "nonexistent");

    assertEquals(TagEditOutcome.UNKNOWN_TAG, result.outcome());
    placed.assertNothingWritten();
  }

  @ParameterizedTest
  @EnumSource(value = Edit.class, names = "CREATE", mode = EnumSource.Mode.EXCLUDE)
  void aPresetTagCannotBeEditedBecauseItIsWorkedOut(Edit edit) {
    TagEditResult result = apply(edit, PlacedTerminal.TERMINAL, owner(), PRESET);

    assertEquals(TagEditOutcome.PRESET_IMMUTABLE, result.outcome());
    placed.assertNothingWritten();
  }

  @ParameterizedTest
  @CsvSource({"CASTLE, DUPLICATE", "wood, PRESET_COLLISION"})
  void aNameAlreadyTakenIsRefusedRatherThanReplacingTheTag(String name, TagNameOutcome reason) {
    TagEditResult result = editor.create(placed.world(), PlacedTerminal.TERMINAL, owner(), name);

    assertEquals(TagEditResult.rejected(reason), result);
    placed.assertNothingWritten();
  }

  @Test
  void aTagPastTheMostANetworkMayHoldIsRefused() {
    placed.configure(
        settings -> {
          NetworkTagSet full = settings.tags();
          for (int made = full.custom().size(); made < NetworkTagSet.MAX_CUSTOM; made++) {
            full = full.withCustomTag("tag-" + made);
          }
          return settings.withTags(full);
        });

    assertEquals(
        TagEditOutcome.TOO_MANY_TAGS,
        editor.create(placed.world(), PlacedTerminal.TERMINAL, owner(), "one more").outcome());
    placed.assertNothingWritten();
  }

  @Test
  void renamingATagKeepsEveryItemItAlreadyHeld() {
    TagEditResult result =
        editor.rename(placed.world(), PlacedTerminal.TERMINAL, owner(), TAG, "The Keep");

    assertTrue(result.isChange());
    assertFalse(tags().contains(TAG));
    assertEquals(Set.of(COBBLESTONE), itemsUnder("the-keep"));
  }

  @Test
  void deletingATagSaysHowManyItemsItComesOff() {
    TagEditResult result = editor.delete(placed.world(), PlacedTerminal.TERMINAL, owner(), TAG);

    assertEquals(TagEditResult.changed(1), result);
    assertFalse(tags().contains(TAG));
    assertEquals(Set.of(), tags().tagIdsFor(COBBLESTONE));
  }

  @Test
  void anItemCanBeAssignedAndUnassignedAgain() {
    assertTrue(assign(DIAMOND, true).isChange());
    assertEquals(Set.of(COBBLESTONE, DIAMOND), itemsUnder(TAG));

    assertTrue(assign(DIAMOND, false).isChange());
    assertEquals(Set.of(COBBLESTONE), itemsUnder(TAG));
  }

  @ParameterizedTest
  @CsvSource({"minecraft:cobblestone, true", "minecraft:diamond, false", "'', true"})
  void anAssignmentThatChangesNothingIsNotWritten(String item, boolean assigned) {
    assertEquals(TagEditOutcome.UNCHANGED, assign(item, assigned).outcome());
    placed.assertNothingWritten();
  }

  @Test
  void assigningEverythingMatchingFilesOnlyWhatTheFilterLetsThrough() {
    editor.create(placed.world(), PlacedTerminal.TERMINAL, owner(), "gems");

    TagEditResult result = assignMatching("gems", ItemFilter.ofQuery(SearchQuery.parse("diam")));

    assertEquals(TagEditResult.changed(1), result);
    assertEquals(Set.of(DIAMOND), itemsUnder("gems"));
  }

  @Test
  void assigningEverythingMatchingCountsOnlyWhatWasNotAlreadyFiled() {
    assertEquals(TagEditResult.changed(1), assignMatching(TAG, ItemFilter.NONE));
    assertEquals(Set.of(COBBLESTONE, DIAMOND), itemsUnder(TAG));
  }

  @Test
  void twoVariantsOfOneItemAreCountedOnceWhenTaggedTogether() {
    ItemVariant damaged =
        ItemVariant.of(
            Items.DIAMOND_PICKAXE,
            ComponentChanges.builder().add(DataComponentTypes.DAMAGE, 50).build());
    OpenTerminalScreen.stock(placed, ItemVariant.of(Items.DIAMOND_PICKAXE), damaged);

    assertEquals(TagEditResult.changed(1), assignMatching(TAG, ItemFilter.NONE));
    assertEquals(Set.of(COBBLESTONE, "minecraft:diamond_pickaxe"), itemsUnder(TAG));
  }

  @Test
  void assigningEverythingMatchingInsideTheCooldownChangesNothing() {
    TagEditResult result =
        editor.assignMatching(
            placed.world(), PlacedTerminal.TERMINAL, owner(), TAG, ItemFilter.NONE, () -> false);

    assertEquals(TagEditOutcome.UNCHANGED, result.outcome());
    placed.assertNothingWritten();
  }

  private TagEditResult apply(Edit edit, BlockPos terminal, TerminalCaller caller, String tag) {
    return switch (edit) {
      case CREATE -> editor.create(placed.world(), terminal, caller, "Fresh");
      case RENAME -> editor.rename(placed.world(), terminal, caller, tag, "Fresh");
      case DELETE -> editor.delete(placed.world(), terminal, caller, tag);
      case ASSIGN -> editor.assign(placed.world(), terminal, caller, tag, DIAMOND, true);
      case UNASSIGN -> editor.assign(placed.world(), terminal, caller, tag, COBBLESTONE, false);
      case ASSIGN_MATCHING ->
          editor.assignMatching(
              placed.world(),
              terminal,
              caller,
              tag,
              ItemFilter.NONE,
              () -> fail("a refused tagging spent the cooldown the real one needs"));
    };
  }

  private TagEditResult assign(String item, boolean assigned) {
    return editor.assign(placed.world(), PlacedTerminal.TERMINAL, owner(), TAG, item, assigned);
  }

  private TagEditResult assignMatching(String tag, ItemFilter filter) {
    return editor.assignMatching(
        placed.world(), PlacedTerminal.TERMINAL, owner(), tag, filter, () -> true);
  }

  private TerminalCaller owner() {
    return TerminalCaller.of(placed.owner());
  }

  private NetworkTagSet tags() {
    return placed.settings().tags();
  }

  private Set<String> itemsUnder(String tag) {
    return tags().byId(tag).orElseThrow().items();
  }
}
