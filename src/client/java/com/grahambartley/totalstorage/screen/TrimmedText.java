package com.grahambartley.totalstorage.screen;

import java.util.ArrayList;
import java.util.List;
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

  public static List<OrderedText> toLines(
      TextRenderer textRenderer, String text, int width, int maxLines) {
    Objects.requireNonNull(text, "text");
    if (width <= 0 || maxLines <= 0) {
      return List.of();
    }
    final TextHandler handler = textRenderer.getTextHandler();
    final List<Integer> starts = new ArrayList<>();
    handler.wrapLines(text, width, Style.EMPTY, false, (style, start, end) -> starts.add(start));
    final int shown = Math.min(starts.size(), maxLines);
    final List<StringVisitable> lines = new ArrayList<>(shown);
    for (int line = 0; line < shown; line++) {
      final boolean last = line == shown - 1;
      final int end = last ? text.length() : starts.get(line + 1);
      final StringVisitable piece =
          StringVisitable.plain(text.substring(starts.get(line), end).strip());
      lines.add(last && starts.size() > maxLines ? trim(handler, piece, width) : piece);
    }
    return Language.getInstance().reorder(lines);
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
