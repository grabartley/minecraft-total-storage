package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerRoleEntry;
import com.grahambartley.totalstorage.terminal.NetworkCapacity;
import com.grahambartley.totalstorage.terminal.NetworkSettingsView;
import com.grahambartley.totalstorage.terminal.NetworkTagEntry;
import com.grahambartley.totalstorage.terminal.NetworkTagView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.lwjgl.glfw.GLFW;

class ContainerCardTest {
  private static final BlockPos CHEST = new BlockPos(1, 64, 2);
  private static final BlockPos ELSEWHERE = new BlockPos(9, 64, 9);
  private static final int BUTTONS_Y = ContainerCardLayout.BUTTONS_TOP + 1;

  private final ContainerCard card = new ContainerCard(7);

  private static NetworkSettingsView settings(
      BlockPos container, ContainerRole role, boolean mayAdminister) {
    return NetworkSettingsView.answered(
        16,
        16,
        64,
        TerminalAccessMode.OWNER,
        mayAdminister,
        true,
        List.of(),
        NetworkCapacity.EMPTY,
        0,
        1,
        List.of(
            new ContainerRoleEntry(
                container, "Ores", role, List.of(), Optional.empty(), 0, 0L, 0, 27, 4.0)));
  }

  private static NetworkTagView tags(int count) {
    return new NetworkTagView(
        true,
        IntStream.range(0, count)
            .mapToObj(index -> new NetworkTagEntry("tag" + index, "tag" + index, false, 0, 0))
            .toList(),
        Optional.empty(),
        Set.of());
  }

  @Test
  void aCardNobodyOpenedShowsNoContainer() {
    assertFalse(card.isOpen());
    assertNull(card.entryIn(settings(CHEST, ContainerRole.GENERAL, true)));
  }

  @Test
  void anOpenCardFindsItsContainerInTheSyncedView() {
    card.open(CHEST);

    assertEquals(CHEST, card.entryIn(settings(CHEST, ContainerRole.GENERAL, true)).container());
  }

  @Test
  void theCardStaysOpenWhileTheServerHasNotAnsweredYet() {
    card.open(CHEST);

    card.fit(NetworkSettingsView.pending(), NetworkTagView.pending());

    assertTrue(card.isOpen());
  }

  @ParameterizedTest
  @CsvSource({"true, true, true", "false, true, false", "true, false, false"})
  void theCardClosesOnceItsContainerLeavesOrThePlayerLosesTheRight(
      boolean stillListed, boolean mayAdminister, boolean open) {
    card.open(CHEST);

    card.fit(
        settings(stillListed ? CHEST : ELSEWHERE, ContainerRole.GENERAL, mayAdminister), tags(2));

    assertEquals(open, card.isOpen());
  }

  @ParameterizedTest
  @CsvSource({"GENERAL, false", "FILTERED, true", "EXCLUDED, false"})
  void theChecklistOnlyScrollsForAFilteredContainer(ContainerRole role, boolean scrolls) {
    card.open(CHEST);

    card.fit(settings(CHEST, role, true), tags(13));

    assertEquals(scrolls, card.list().scrollBy(1));
  }

  @ParameterizedTest
  @EnumSource(ContainerRole.class)
  void hoveringTheRoleButtonExplainsTheRole(ContainerRole role) {
    card.open(CHEST);
    final NetworkSettingsView view = settings(CHEST, role, true);

    assertEquals(
        ContainerRowText.roleMeaning(role),
        card.tooltipAt(view, ContainerCardLayout.ROLE_X, BUTTONS_Y));
    assertNull(card.tooltipAt(view, ContainerCardLayout.RENAME_X, BUTTONS_Y));
  }

  @Test
  void aClickOffTheCardClosesIt() {
    card.open(CHEST);

    assertTrue(
        card.mouseClicked(
            settings(CHEST, ContainerRole.GENERAL, true),
            tags(0),
            ContainerCardLayout.FRAME.left() - 1,
            ContainerCardLayout.FRAME.top(),
            GridClick.LEFT_BUTTON));

    assertFalse(card.isOpen());
  }

  @Test
  void renamingTakesTheKeyboardAndEscapeBacksOutOneStepAtATime() {
    final NetworkSettingsView view = settings(CHEST, ContainerRole.GENERAL, true);
    card.open(CHEST);

    card.mouseClicked(
        view, tags(0), ContainerCardLayout.RENAME_X, BUTTONS_Y, GridClick.LEFT_BUTTON);
    assertTrue(card.isRenaming());
    assertNull(card.tooltipAt(view, ContainerCardLayout.ROLE_X, BUTTONS_Y));

    assertTrue(card.keyPressed(GLFW.GLFW_KEY_ESCAPE, false));
    assertFalse(card.isRenaming());
    assertTrue(card.isOpen());

    assertTrue(card.keyPressed(GLFW.GLFW_KEY_ESCAPE, false));
    assertFalse(card.isOpen());
  }

  @Test
  void aClickOffTheNamePromptOnlyClosesThePrompt() {
    final NetworkSettingsView view = settings(CHEST, ContainerRole.GENERAL, true);
    card.open(CHEST);
    card.mouseClicked(
        view, tags(0), ContainerCardLayout.RENAME_X, BUTTONS_Y, GridClick.LEFT_BUTTON);

    card.mouseClicked(view, tags(0), TextPromptPanel.FRAME.left() - 1, 0, GridClick.LEFT_BUTTON);

    assertFalse(card.isRenaming());
    assertTrue(card.isOpen());
  }

  @Test
  void aRightClickOnRenameDoesNothing() {
    card.open(CHEST);

    card.mouseClicked(
        settings(CHEST, ContainerRole.GENERAL, true),
        tags(0),
        ContainerCardLayout.RENAME_X,
        BUTTONS_Y,
        GridClick.RIGHT_BUTTON);

    assertFalse(card.isRenaming());
  }
}
