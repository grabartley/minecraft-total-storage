package com.grahambartley.totalstorage.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.grahambartley.totalstorage.screenhandler.TerminalSettingsLayout;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SettingsSectionTest {
  @ParameterizedTest
  @EnumSource(SettingsSection.class)
  void aClickAnywhereOnASectionTabReachesIt(SettingsSection section) {
    int left = TerminalSettingsLayout.sectionTabX(section.index());

    assertEquals(section, SettingsSection.at(left, TerminalSettingsLayout.SECTION_TAB_Y));
    assertEquals(
        section,
        SettingsSection.at(
            left + TerminalSettingsLayout.SECTION_TAB_WIDTH - 1,
            TerminalSettingsLayout.FRAME_Y - 1));
  }

  @Test
  void aClickBelowTheStripIsNoSection() {
    assertNull(SettingsSection.at(TerminalSettingsLayout.FRAME_X, TerminalSettingsLayout.FRAME_Y));
    assertNull(
        SettingsSection.at(
            TerminalSettingsLayout.FRAME_X - 1, TerminalSettingsLayout.SECTION_TAB_Y));
  }
}
