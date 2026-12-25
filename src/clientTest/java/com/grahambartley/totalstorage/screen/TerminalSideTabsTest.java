package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TerminalSideTabsTest {
  @ParameterizedTest
  @EnumSource(TerminalTab.class)
  void aClickAnywhereOnATabReachesIt(TerminalTab tab) {
    final int top = TerminalSideTabs.top(tab);

    assertEquals(tab, TerminalSideTabs.at(TerminalSideTabs.X, top));
    assertEquals(
        tab,
        TerminalSideTabs.at(
            TerminalSideTabs.X + TerminalSideTabs.WIDTH - 1, top + TerminalSideTabs.HEIGHT - 1));
  }

  @Test
  void aClickBesideOrBetweenTheTabsIsNoTab() {
    final int top = TerminalSideTabs.top(TerminalTab.ITEMS);

    assertNull(TerminalSideTabs.at(TerminalSideTabs.X + TerminalSideTabs.WIDTH, top));
    assertNull(TerminalSideTabs.at(TerminalSideTabs.SELECTED_X - 1, top));
    assertNull(TerminalSideTabs.at(TerminalSideTabs.X, top - 2));
    assertNull(TerminalSideTabs.at(TerminalSideTabs.X, top + TerminalSideTabs.HEIGHT + 2));
  }

  @ParameterizedTest
  @EnumSource(TerminalTab.class)
  void everyIconHasAsMuchTabAboveItAsBelowIt(TerminalTab tab) {
    final int top = TerminalSideTabs.top(tab);

    assertEquals(
        top + TerminalSideTabs.HEIGHT - TerminalSideTabs.iconY(tab) - TerminalSideTabs.ICON_SIZE,
        TerminalSideTabs.iconY(tab) - top);
  }
}
