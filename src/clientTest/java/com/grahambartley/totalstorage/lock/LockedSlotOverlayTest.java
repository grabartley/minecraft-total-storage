package com.grahambartley.totalstorage.lock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.config.ClientPreferences;
import com.grahambartley.totalstorage.config.ClientPreferencesStore;
import com.grahambartley.totalstorage.screen.HintLine;
import com.grahambartley.totalstorage.screen.HintTooltipData;
import com.grahambartley.totalstorage.screen.TerminalScreen;
import com.grahambartley.totalstorage.screen.TerminalSprite;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.FurnaceScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InOrder;

class LockedSlotOverlayTest {
  private static final int LEFT = 44;
  private static final int TOP = 17;

  private static final String PREFIX = "screen.total-storage.lock.";

  private static final Text NAME = Text.literal("Diamond Sword");

  @TempDir Path folder;

  @BeforeEach
  void turnTheTintOn() {
    ClientPreferencesStore.save(
        folder.resolve("client.json"),
        ClientPreferences.defaults().withLockedSlotTintVisible(true));
  }

  @AfterEach
  void putTheDefaultsBack() {
    ClientPreferencesStore.save(folder.resolve("client.json"), ClientPreferences.defaults());
  }

  static Stream<Arguments> screens() {
    return Stream.of(
        Arguments.of("the terminal", mock(TerminalScreen.class), true),
        Arguments.of("the player inventory", mock(InventoryScreen.class), false),
        Arguments.of("a furnace", mock(FurnaceScreen.class), false),
        Arguments.of("a chest", mock(GenericContainerScreen.class), false),
        Arguments.of("a shulker box", mock(ShulkerBoxScreen.class), false),
        Arguments.of("no screen", null, false));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void aLockedSlotIsTintedOnlyOnTheTerminal(String name, Screen screen, boolean terminal) {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawTint(context, screen, true, LEFT, TOP);

    verify(context, times(terminal ? 1 : 0)).fill(LEFT, TOP, LEFT + 16, TOP + 16, 0x60FFAA00);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void anUnlockedSlotIsNeverTinted(String name, Screen screen, boolean terminal) {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawTint(context, screen, false, LEFT, TOP);

    verify(context, never()).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
  }

  @Test
  void aFlatBadgeIsTheFiveBySixPadlockAtTheGivenCorner() {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawFlatBadge(context, LEFT, TOP);

    verify(context).drawGuiTexture(TerminalSprite.LOCKED_SLOT.id(), LEFT, TOP, 5, 6);
  }

  @Test
  void aFlatBadgeLeavesTheMatricesAlone() {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawFlatBadge(context, LEFT, TOP);

    verify(context, never()).getMatrices();
  }

  @Test
  void aBadgeOnASlotIsLiftedAboveTheItemAndThenPutBack() {
    final DrawContext context = mock(DrawContext.class);
    final MatrixStack matrices = mock(MatrixStack.class);
    when(context.getMatrices()).thenReturn(matrices);

    LockedSlotOverlay.drawBadge(context, mock(TerminalScreen.class), true, LEFT, TOP);

    final InOrder order = inOrder(matrices, context);
    order.verify(matrices).push();
    order.verify(matrices).translate(0.0f, 0.0f, 300.0f);
    order.verify(context).drawGuiTexture(TerminalSprite.LOCKED_SLOT.id(), LEFT, TOP, 5, 6);
    order.verify(matrices).pop();
    verify(matrices).translate(anyFloat(), anyFloat(), anyFloat());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void aLockedSlotWearsTheBadgeOnlyOnTheTerminal(String name, Screen screen, boolean terminal) {
    final DrawContext context = mock(DrawContext.class);
    when(context.getMatrices()).thenReturn(mock(MatrixStack.class));

    LockedSlotOverlay.drawBadge(context, screen, true, LEFT, TOP);

    verify(context, times(terminal ? 1 : 0))
        .drawGuiTexture(TerminalSprite.LOCKED_SLOT.id(), LEFT, TOP, 5, 6);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("screens")
  void anUnlockedSlotNeverWearsTheBadge(String name, Screen screen, boolean terminal) {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawBadge(context, screen, false, LEFT, TOP);

    verify(context, never()).drawGuiTexture(any(), anyInt(), anyInt(), anyInt(), anyInt());
  }

  private static Slot inventorySlot(int index) {
    return new Slot(mock(PlayerInventory.class), index, LEFT, TOP);
  }

  @Test
  void altPutsADottedRingInsideASlotThatCanBeLocked() {
    final DrawContext context = mock(DrawContext.class);
    when(context.getMatrices()).thenReturn(mock(MatrixStack.class));

    LockedSlotOverlay.drawLockableRing(context, inventorySlot(9), false, true);

    final Set<List<Integer>> dots = new HashSet<>();
    for (int step = 0; step < 12; step += 2) {
      dots.add(List.of(LEFT + 2 + step, TOP + 2));
      dots.add(List.of(LEFT + 13 - step, TOP + 13));
      dots.add(List.of(LEFT + 2, TOP + 13 - step));
      dots.add(List.of(LEFT + 13, TOP + 2 + step));
    }
    for (final List<Integer> dot : dots) {
      final int x = dot.get(0);
      final int y = dot.get(1);
      verify(context, atLeastOnce()).fill(x, y, x + 1, y + 1, 0x8CFFFFFF);
    }
    verify(context, times(24)).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
  }

  static Stream<Arguments> slotsWithoutARing() {
    return Stream.of(
        Arguments.of("alt is not held", inventorySlot(9), false, false),
        Arguments.of("the slot is already locked", inventorySlot(9), true, true),
        Arguments.of(
            "the slot is a chest's", new Slot(mock(Inventory.class), 9, 0, 0), false, true),
        Arguments.of("there is no slot", null, false, true));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("slotsWithoutARing")
  void noRingIsDrawnWhen(String reason, Slot slot, boolean locked, boolean altDown) {
    final DrawContext context = mock(DrawContext.class);

    LockedSlotOverlay.drawLockableRing(context, slot, locked, altDown);

    verify(context, never()).fill(anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
  }

  private static String keyOf(Text text) {
    return ((TranslatableTextContent) text.getContent()).getKey();
  }

  @ParameterizedTest
  @CsvSource({"false, alt", "true, option"})
  void theHintsShowTheBadgeMeaningLockedThenTheModifierToUnlock(boolean onMac, String key) {
    final List<HintLine> hints = LockedSlotOverlay.unlockHints(onMac);

    assertEquals(2, hints.size());
    assertEquals(new HintLine.LockBadge(), hints.get(0).parts().get(0));
    assertEquals(PREFIX + "locked", keyOf(((HintLine.Words) hints.get(0).parts().get(1)).text()));
    assertEquals(
        "screen.total-storage.terminal.key." + key,
        keyOf(((HintLine.Key) hints.get(1).parts().get(0)).label()));
    assertEquals(PREFIX + "unlock", keyOf(((HintLine.Words) hints.get(1).parts().get(1)).text()));
  }

  @Test
  void anItemWithoutItsOwnTooltipDataGetsTheLockHints() {
    final Optional<TooltipData> data = LockedSlotOverlay.tooltipData(Optional.empty(), false);

    assertEquals(Optional.of(new HintTooltipData(LockedSlotOverlay.unlockHints(false))), data);
  }

  @Test
  void anItemWithItsOwnTooltipDataKeepsIt() {
    final Optional<TooltipData> own = Optional.of(mock(TooltipData.class));

    assertSame(own, LockedSlotOverlay.tooltipData(own, true));
  }

  @Test
  void anItemWhoseHintsAreDrawnAsDataNeedsNoExtraText() {
    final List<Text> lines = List.of(NAME);

    assertSame(lines, LockedSlotOverlay.tooltipLines(lines, false, false));
  }

  @ParameterizedTest
  @CsvSource({"false, unlock.plain", "true, unlock.plain.mac"})
  void anItemWithItsOwnDataGetsTheLockExplainedInPlainText(boolean onMac, String unlock) {
    final List<Text> lines = List.of(NAME);

    final List<Text> extended = LockedSlotOverlay.tooltipLines(lines, true, onMac);

    assertEquals(List.of(NAME), lines);
    assertEquals(3, extended.size());
    assertSame(NAME, extended.get(0));
    assertEquals(PREFIX + "locked", keyOf(extended.get(1)));
    assertEquals(Formatting.GRAY.getColorValue(), extended.get(1).getStyle().getColor().getRgb());
    assertEquals(PREFIX + unlock, keyOf(extended.get(2)));
    assertEquals(
        Formatting.DARK_GRAY.getColorValue(), extended.get(2).getStyle().getColor().getRgb());
  }
}
