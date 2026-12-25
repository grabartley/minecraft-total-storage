package com.grahambartley.totalstorage.compat;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import com.grahambartley.shared.config.client.api.ConfigScreens;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.stream.Stream;
import net.minecraft.client.gui.screen.Screen;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

class TotalStorageModMenuTest {
  static Stream<Arguments> openers() {
    return Stream.of(Arguments.of((Screen) null), Arguments.of(mock(Screen.class)));
  }

  @ParameterizedTest
  @MethodSource("openers")
  void modMenuIsHandedThisModsSettingsScreenForItsOpener(Screen opener) {
    final Screen settings = mock(Screen.class);
    try (MockedStatic<ConfigScreens> screens = mockStatic(ConfigScreens.class)) {
      screens
          .when(() -> ConfigScreens.create(TotalStorageConfig.SPEC, opener))
          .thenReturn(settings);

      assertSame(settings, new TotalStorageModMenu().getModConfigScreenFactory().create(opener));
    }
  }
}
