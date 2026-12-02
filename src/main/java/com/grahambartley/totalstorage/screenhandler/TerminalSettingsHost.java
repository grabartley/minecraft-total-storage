package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.filter.SearchQuery;
import net.minecraft.util.math.BlockPos;

public interface TerminalSettingsHost {
  double REACH = 4.0;

  int syncId();

  BlockPos terminal();

  TerminalSettingsState settings();

  TerminalTagState tags();

  default SearchQuery searchQuery() {
    return SearchQuery.EMPTY;
  }
}
