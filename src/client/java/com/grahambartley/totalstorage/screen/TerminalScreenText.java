package com.grahambartley.totalstorage.screen;

import com.grahambartley.totalstorage.TotalStorage;
import com.grahambartley.totalstorage.access.TrustEditOutcome;
import com.grahambartley.totalstorage.listing.ListingRow;
import com.grahambartley.totalstorage.tag.TagNameOutcome;
import com.grahambartley.totalstorage.tag.TagNameRule;
import com.grahambartley.totalstorage.terminal.OwnedTerminal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TerminalScreenText {
  private static final String PREFIX = "screen." + TotalStorage.MOD_ID + ".terminal.";

  private TerminalScreenText() {}

  public static MutableText of(String suffix, Object... arguments) {
    return Text.translatable(PREFIX + suffix, arguments);
  }

  public static Text tagNameRefusal(TagNameOutcome outcome) {
    return switch (outcome) {
      case OK -> throw new IllegalArgumentException("an accepted name has no refusal to show");
      case BLANK -> of("tags.name.refused.blank");
      case TOO_LONG -> of("tags.name.refused.too_long", TagNameRule.MAX_LENGTH);
      case ILLEGAL_CHARACTER -> of("tags.name.refused.illegal");
      case DUPLICATE -> of("tags.name.refused.duplicate");
      case PRESET_COLLISION -> of("tags.name.refused.preset");
    };
  }

  public static Text trustRefusal(TrustEditOutcome outcome, String player) {
    return switch (outcome) {
      case UNKNOWN_PLAYER -> Text.translatable("argument.player.unknown");
      case ALREADY_TRUSTED -> of("settings.trusted.already", player);
      case NOT_TRUSTED -> of("settings.trusted.missing", player);
      case ADDED, REMOVED, DENIED -> Text.empty();
    };
  }

  public static Text tagSource(OwnedTerminal source) {
    return source.customTags() == 1
        ? of("tags.copy.row.one", source.pos().getX(), source.pos().getY(), source.pos().getZ())
        : of(
            "tags.copy.row",
            source.pos().getX(),
            source.pos().getY(),
            source.pos().getZ(),
            source.customTags());
  }

  public static Text tagBulkHint(int matching) {
    return matching == 1 ? of("tags.assign.bulk.one") : of("tags.assign.bulk", matching);
  }

  public static <V> List<Text> listingDetails(ListingRow<V> row) {
    Objects.requireNonNull(row, "row");
    final List<Text> lines = new ArrayList<>(2);
    lines.add(of("total", ItemCountFormat.exact(row.count())).formatted(Formatting.GRAY));
    if (row.isSpreadAcrossContainers()) {
      lines.add(of("containers", row.providerCount()).formatted(Formatting.DARK_GRAY));
    }
    return List.copyOf(lines);
  }
}
