package com.grahambartley.totalstorage.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.shared.config.api.ConfigFiles;
import com.grahambartley.shared.config.api.ConfigValues;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class TotalStorageConfigTest {
  @TempDir Path folder;

  static Stream<Arguments> worldValues() {
    return Stream.of(
        Arguments.of(
            "defaultTerminalAccessMode",
            "\"trusted\"",
            TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE,
            TerminalAccessMode.TRUSTED),
        Arguments.of(
            "defaultTerminalAccessMode",
            "\"Open\"",
            TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE,
            TerminalAccessMode.OPEN),
        Arguments.of("maxTerminalRadius", "24", TotalStorageConfig.MAX_TERMINAL_RADIUS, 24),
        Arguments.of("maxTerminalRadius", "\"24\"", TotalStorageConfig.MAX_TERMINAL_RADIUS, 24),
        Arguments.of("maxTerminalRadius", "900", TotalStorageConfig.MAX_TERMINAL_RADIUS, 64),
        Arguments.of("quickStackRadius", "12", TotalStorageConfig.QUICK_STACK_RADIUS, 12),
        Arguments.of(
            "sortOrdering",
            "\"display_name\"",
            TotalStorageConfig.SORT_ORDERING,
            SortOrdering.DISPLAY_NAME),
        Arguments.of("sortButtonEnabled", "false", TotalStorageConfig.SORT_BUTTON_ENABLED, false),
        Arguments.of("quickStackEnabled", "false", TotalStorageConfig.QUICK_STACK_ENABLED, false),
        Arguments.of(
            "depositAllSkipsHotbar", "true", TotalStorageConfig.DEPOSIT_ALL_SKIPS_HOTBAR, true),
        Arguments.of(
            "nearCapacityWarningPercent",
            "75",
            TotalStorageConfig.NEAR_CAPACITY_WARNING_PERCENT,
            75),
        Arguments.of(
            "expensiveOperationCooldownTicks",
            "33",
            TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS,
            33),
        Arguments.of("movesPerTickBudget", "128", TotalStorageConfig.MOVES_PER_TICK_BUDGET, 128),
        Arguments.of(
            "largeOperationContainers", "5", TotalStorageConfig.LARGE_OPERATION_CONTAINERS, 5),
        Arguments.of(
            "containerEligibilityOverrides",
            "{\"minecraft:barrel\": false, \"hopper\": true, \"othermod:crate\": true}",
            TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES,
            Map.of(
                Identifier.ofVanilla("barrel"),
                false,
                Identifier.ofVanilla("hopper"),
                true,
                Identifier.of("othermod", "crate"),
                true)));
  }

  @ParameterizedTest(name = "{0} = {1}")
  @MethodSource("worldValues")
  <T> void aWorldFileKeepsEveryValueInIt(String key, String saved, Setting<T> setting, T expected)
      throws IOException {
    save("server-config.json", key, saved);

    assertEquals(expected, ConfigFiles.loadWorld(TotalStorageConfig.SPEC, folder).get(setting));
  }

  @Test
  void aWholeWorldFileKeepsAllOfItsValuesTogether() throws IOException {
    write(
        "server-config.json",
        """
        {
          "maxTerminalRadius": 40,
          "defaultTerminalAccessMode": "open",
          "sortOrdering": "display_name",
          "sortButtonEnabled": false,
          "quickStackRadius": 12,
          "quickStackEnabled": false,
          "depositAllSkipsHotbar": true,
          "nearCapacityWarningPercent": 75,
          "expensiveOperationCooldownTicks": 33,
          "movesPerTickBudget": 128,
          "largeOperationContainers": 5,
          "containerEligibilityOverrides": {
            "minecraft:barrel": false,
            "othermod:crate": true
          }
        }
        """);
    final Map<Setting<?>, Object> expected =
        Map.ofEntries(
            Map.entry(TotalStorageConfig.MAX_TERMINAL_RADIUS, 40),
            Map.entry(TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE, TerminalAccessMode.OPEN),
            Map.entry(TotalStorageConfig.SORT_ORDERING, SortOrdering.DISPLAY_NAME),
            Map.entry(TotalStorageConfig.SORT_BUTTON_ENABLED, false),
            Map.entry(TotalStorageConfig.QUICK_STACK_RADIUS, 12),
            Map.entry(TotalStorageConfig.QUICK_STACK_ENABLED, false),
            Map.entry(TotalStorageConfig.DEPOSIT_ALL_SKIPS_HOTBAR, true),
            Map.entry(TotalStorageConfig.NEAR_CAPACITY_WARNING_PERCENT, 75),
            Map.entry(TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS, 33),
            Map.entry(TotalStorageConfig.MOVES_PER_TICK_BUDGET, 128),
            Map.entry(TotalStorageConfig.LARGE_OPERATION_CONTAINERS, 5),
            Map.entry(
                TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES,
                Map.of(
                    Identifier.ofVanilla("barrel"),
                    false,
                    Identifier.of("othermod", "crate"),
                    true)));

    final ConfigValues loaded = ConfigFiles.loadWorld(TotalStorageConfig.SPEC, folder);

    assertEquals(
        expected,
        expected.keySet().stream().collect(Collectors.toMap(Function.identity(), loaded::get)));
  }

  static Stream<Arguments> clientValues() {
    return Stream.of(
        Arguments.of("sortButtonVisible", "false", TotalStorageConfig.SORT_BUTTON_VISIBLE, false),
        Arguments.of(
            "screenButtonAnchor",
            "\"outside_bottom_right\"",
            TotalStorageConfig.SCREEN_BUTTON_ANCHOR,
            ScreenButtonAnchor.OUTSIDE_BOTTOM_RIGHT),
        Arguments.of(
            "lockedSlotTintVisible", "true", TotalStorageConfig.LOCKED_SLOT_TINT_VISIBLE, true));
  }

  @ParameterizedTest(name = "{0} = {1}")
  @MethodSource("clientValues")
  <T> void aClientFileKeepsEveryValueInIt(String key, String saved, Setting<T> setting, T expected)
      throws IOException {
    save("client.json", key, saved);

    assertEquals(expected, ConfigFiles.loadClient(TotalStorageConfig.SPEC, folder).get(setting));
  }

  private void save(String name, String key, String value) throws IOException {
    write(name, "{\"" + key + "\": " + value + "}");
  }

  private void write(String name, String json) throws IOException {
    final Path file = folder.resolve("total-storage").resolve(name);
    Files.createDirectories(file.getParent());
    Files.writeString(file, json);
  }
}
