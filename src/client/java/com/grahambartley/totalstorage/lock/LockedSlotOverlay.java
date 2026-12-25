package com.grahambartley.totalstorage.lock;

import com.grahambartley.shared.config.client.api.ClientSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.screen.HintLine;
import com.grahambartley.totalstorage.screen.HintTooltipData;
import com.grahambartley.totalstorage.screen.TerminalScreen;
import com.grahambartley.totalstorage.screen.TerminalSprite;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.tooltip.TooltipData;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class LockedSlotOverlay {
  public static final int BADGE_WIDTH = 5;
  public static final int BADGE_HEIGHT = 6;

  private static final int SLOT_SIZE = 16;
  private static final int TINT = 0x60FFAA00;
  private static final float BADGE_DEPTH = 300.0f;
  private static final int RING_INSET = 2;
  private static final int RING_SIZE = SLOT_SIZE - 2 * RING_INSET;
  private static final int RING_COLOUR = 0x8CFFFFFF;
  private static final float RING_DEPTH = 250.0f;
  private static final String TOOLTIP = "screen.total-storage.lock.";

  private LockedSlotOverlay() {}

  public static void drawTint(
      DrawContext context, Screen screen, boolean locked, int left, int top) {
    if (showsLocks(screen, locked)
        && ClientSettings.value(TotalStorageConfig.LOCKED_SLOT_TINT_VISIBLE)) {
      context.fill(left, top, left + SLOT_SIZE, top + SLOT_SIZE, TINT);
    }
  }

  public static void drawBadge(
      DrawContext context, Screen screen, boolean locked, int left, int top) {
    if (!showsLocks(screen, locked)) {
      return;
    }
    context.getMatrices().push();
    context.getMatrices().translate(0.0f, 0.0f, BADGE_DEPTH);
    drawFlatBadge(context, left, top);
    context.getMatrices().pop();
  }

  public static void drawFlatBadge(DrawContext context, int left, int top) {
    TerminalSprite.LOCKED_SLOT.draw(context, left, top, BADGE_WIDTH, BADGE_HEIGHT);
  }

  public static void drawLockableRing(
      DrawContext context, Slot slot, boolean locked, boolean altDown) {
    if (!altDown || locked || !LockedSlotState.isLockable(slot)) {
      return;
    }
    final int left = slot.x + RING_INSET;
    final int top = slot.y + RING_INSET;
    final int last = RING_SIZE - 1;
    context.getMatrices().push();
    context.getMatrices().translate(0.0f, 0.0f, RING_DEPTH);
    for (int step = 0; step < RING_SIZE; step += 2) {
      drawDot(context, left + step, top);
      drawDot(context, left + last - step, top + last);
      drawDot(context, left, top + last - step);
      drawDot(context, left + last, top + step);
    }
    context.getMatrices().pop();
  }

  private static List<HintLine> unlockHints(boolean onMac) {
    return List.of(
        HintLine.of(HintLine.badge(), HintLine.words(Text.translatable(TOOLTIP + "locked"))),
        HintLine.of(
            HintLine.key(onMac ? "option" : "alt"),
            HintLine.words(Text.translatable(TOOLTIP + "unlock"))));
  }

  public static Optional<TooltipData> tooltipData(Optional<TooltipData> data, boolean onMac) {
    return data.isPresent() ? data : Optional.of(new HintTooltipData(unlockHints(onMac)));
  }

  public static List<Text> tooltipLines(
      List<Text> lines, boolean itemHasItsOwnData, boolean onMac) {
    if (!itemHasItsOwnData) {
      return lines;
    }
    final List<Text> extended = new ArrayList<>(lines);
    extended.add(Text.translatable(TOOLTIP + "locked").formatted(Formatting.GRAY));
    extended.add(
        Text.translatable(TOOLTIP + (onMac ? "unlock.plain.mac" : "unlock.plain"))
            .formatted(Formatting.DARK_GRAY));
    return extended;
  }

  private static boolean showsLocks(Screen screen, boolean locked) {
    return locked && screen instanceof TerminalScreen;
  }

  private static void drawDot(DrawContext context, int x, int y) {
    context.fill(x, y, x + 1, y + 1, RING_COLOUR);
  }
}
