package com.grahambartley.totalstorage.terminal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import com.grahambartley.totalstorage.config.TestConfigs;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerEligibilityRefreshTest {
  private static final TotalStorageConfig DEFAULTS = TotalStorageConfig.defaults();
  private static final TotalStorageConfig FURNACE_ADDED =
      TestConfigs.withOverrides(Map.of("minecraft:furnace", true));
  private static final TotalStorageConfig FURNACE_REFUSED =
      TestConfigs.withOverrides(Map.of("minecraft:furnace", false));

  private final TerminalPower power = mock(TerminalPower.class);
  private final MinecraftServer server = mock(MinecraftServer.class);
  private final ContainerEligibilityRefresh refresh = new ContainerEligibilityRefresh(power);

  static Stream<Arguments> changes() {
    return Stream.of(
        Arguments.of("no overrides at all", DEFAULTS, List.of(DEFAULTS), 0),
        Arguments.of(
            "another setting", DEFAULTS, List.of(TestConfigs.withInts(8, 8, 90, 10, 64)), 0),
        Arguments.of("an override added", DEFAULTS, List.of(FURNACE_ADDED), 1),
        Arguments.of("the same override twice", DEFAULTS, List.of(FURNACE_ADDED, FURNACE_ADDED), 1),
        Arguments.of("an override flipped", DEFAULTS, List.of(FURNACE_ADDED, FURNACE_REFUSED), 2),
        Arguments.of("an override withdrawn", DEFAULTS, List.of(FURNACE_ADDED, DEFAULTS), 2),
        Arguments.of("the override it loaded with", FURNACE_ADDED, List.of(FURNACE_ADDED), 0),
        Arguments.of("a loaded override withdrawn", FURNACE_ADDED, List.of(DEFAULTS), 1));
  }

  @ParameterizedTest(name = "{0}: {3}")
  @MethodSource("changes")
  void everyNetworkIsRescannedEachTimeTheOverridesMove(
      String change, TotalStorageConfig loaded, List<TotalStorageConfig> changes, int rescans) {
    refresh.seed(loaded);

    changes.forEach(config -> refresh.serverConfigChanged(server, config));

    verify(power, times(rescans)).rescanAll(server);
  }

  @Test
  void aChangeWithNoServerRunningRescansNothing() {
    refresh.serverConfigChanged(null, FURNACE_ADDED);

    verify(power, never()).rescanAll(null);
  }
}
