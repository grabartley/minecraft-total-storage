package com.grahambartley.totalstorage.screen;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.HoveredTooltipPositioner;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

public final class HintTooltip {
  private static final int MAX_WIDTH = 200;

  private HintTooltip() {}

  public static void register() {
    TooltipComponentCallback.EVENT.register(
        data ->
            data instanceof HintTooltipData hints ? new HintTooltipComponent(hints.lines()) : null);
  }

  public static void draw(
      DrawContext context,
      TextRenderer textRenderer,
      List<Text> lines,
      List<HintLine> hints,
      int mouseX,
      int mouseY) {
    final List<TooltipComponent> components = new ArrayList<>();
    final int width = Math.max(1, Math.min(MAX_WIDTH, context.getScaledWindowWidth() / 2));
    for (final Text line : lines) {
      final List<OrderedText> wrapped = textRenderer.wrapLines(line, width);
      if (wrapped.isEmpty()) {
        components.add(TooltipComponent.of(OrderedText.EMPTY));
      }
      wrapped.forEach(piece -> components.add(TooltipComponent.of(piece)));
    }
    if (!hints.isEmpty()) {
      components.add(new HintTooltipComponent(hints));
    }
    if (components.isEmpty()) {
      return;
    }
    final var matrices = context.getMatrices();
    matrices.push();
    try {
      matrices.translate(0.0F, 0.0F, PromptFrame.ELEVATION);
      context.drawTooltip(
          textRenderer, components, mouseX, mouseY, HoveredTooltipPositioner.INSTANCE);
    } finally {
      matrices.pop();
    }
  }
}
