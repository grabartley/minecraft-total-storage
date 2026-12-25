package com.grahambartley.totalstorage.screen;

import java.util.Objects;
import net.minecraft.client.font.TextHandler;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Language;
import net.minecraft.util.math.MathHelper;

public final class TrimmedText {
  private static final StringVisitable ELLIPSIS = StringVisitable.plain("...");

  private TrimmedText() {}

  public static OrderedText toWidth(TextRenderer textRenderer, Text text, int width) {
    Objects.requireNonNull(text, "text");
    return Language.getInstance().reorder(trim(textRenderer.getTextHandler(), text, width));
  }

  private static StringVisitable trim(TextHandler handler, StringVisitable text, int width) {
    if (width <= 0) {
      return StringVisitable.EMPTY;
    }
    if (widthOf(handler, text) <= width) {
      return text;
    }
    final int kept = width - widthOf(handler, ELLIPSIS);
    if (kept <= 0) {
      return StringVisitable.EMPTY;
    }
    return StringVisitable.concat(handler.trimToWidth(text, kept, Style.EMPTY), ELLIPSIS);
  }

  private static int widthOf(TextHandler handler, StringVisitable text) {
    return MathHelper.ceil(handler.getWidth(text));
  }
}
