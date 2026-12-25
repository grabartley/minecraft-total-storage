package com.grahambartley.totalstorage.config;

import com.grahambartley.totalstorage.TotalStorage;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.text.Text;

public enum TerminalAccessMode {
  OWNER,
  TRUSTED,
  OPEN;

  public String id() {
    return name().toLowerCase(Locale.ROOT);
  }

  public Text displayName() {
    return Text.translatable(
        "config." + TotalStorage.MOD_ID + ".defaults.defaultTerminalAccessMode." + id());
  }

  public static Optional<TerminalAccessMode> fromId(String id) {
    if (id == null) {
      return Optional.empty();
    }
    for (TerminalAccessMode mode : values()) {
      if (mode.id().equalsIgnoreCase(id.trim())) {
        return Optional.of(mode);
      }
    }
    return Optional.empty();
  }
}
