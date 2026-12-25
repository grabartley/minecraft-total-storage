package com.grahambartley.totalstorage.config;

import com.grahambartley.shared.config.api.CommandLayout;
import com.grahambartley.shared.config.api.ConfigSection;
import com.grahambartley.shared.config.api.ConfigSpec;
import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.SettingUnit;
import com.grahambartley.totalstorage.TotalStorage;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.Map;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class TotalStorageConfig {
  public static final String COMMAND_ROOT = "totalstorage";
  public static final String COMMAND_GROUP = "config";

  public static final Setting<Integer> MAX_TERMINAL_RADIUS =
      Setting.integer(
              "maxTerminalRadius",
              TerminalSettings.DEFAULT_RADIUS,
              TerminalSettings.MIN_RADIUS,
              TerminalSettings.MAX_RADIUS)
          .unit(SettingUnit.BLOCKS);
  public static final Setting<TerminalAccessMode> DEFAULT_TERMINAL_ACCESS_MODE =
      Setting.choice("defaultTerminalAccessMode", TerminalSettings.DEFAULT_ACCESS_MODE);
  public static final Setting<Integer> QUICK_STACK_RADIUS =
      Setting.integer("quickStackRadius", 8, 1, 64).unit(SettingUnit.BLOCKS);

  public static final Setting<SortOrdering> SORT_ORDERING =
      Setting.choice("sortOrdering", SortOrdering.REGISTRY_ID);
  public static final Setting<Boolean> SORT_BUTTON_ENABLED =
      Setting.bool("sortButtonEnabled", true);

  public static final Setting<Boolean> QUICK_STACK_ENABLED =
      Setting.bool("quickStackEnabled", true);
  public static final Setting<Boolean> DEPOSIT_ALL_SKIPS_HOTBAR =
      Setting.bool("depositAllSkipsHotbar", false);
  public static final Setting<Integer> NEAR_CAPACITY_WARNING_PERCENT =
      Setting.integer("nearCapacityWarningPercent", 90, 0, 100).unit(SettingUnit.PERCENT);

  public static final Setting<Map<Identifier, Boolean>> CONTAINER_ELIGIBILITY_OVERRIDES =
      Setting.identifierFlags("containerEligibilityOverrides", RegistryKeys.BLOCK, Map.of());

  public static final Setting<Integer> EXPENSIVE_OPERATION_COOLDOWN_TICKS =
      Setting.integer("expensiveOperationCooldownTicks", 10, 0, 200).unit(SettingUnit.TICKS);
  public static final Setting<Integer> MOVES_PER_TICK_BUDGET =
      Setting.integer("movesPerTickBudget", 64, 1, 1024);
  public static final Setting<Integer> LARGE_OPERATION_CONTAINERS =
      Setting.integer("largeOperationContainers", 8, 0, 1024);

  public static final Setting<Boolean> SORT_BUTTON_VISIBLE =
      Setting.bool("sortButtonVisible", true);
  public static final Setting<ScreenButtonAnchor> SCREEN_BUTTON_ANCHOR =
      Setting.choice("screenButtonAnchor", ScreenButtonAnchor.INSIDE_TOP_RIGHT);
  public static final Setting<Boolean> LOCKED_SLOT_TINT_VISIBLE =
      Setting.bool("lockedSlotTintVisible", false);

  public static final ConfigSpec SPEC =
      ConfigSpec.builder(TotalStorage.MOD_ID)
          .worldFile("total-storage/server-config.json")
          .clientFile("total-storage/client.json")
          .legacyReader(new HandTypedValues())
          .commandRoot(COMMAND_ROOT, "ts")
          .commandGroup(COMMAND_GROUP)
          .commandLayout(CommandLayout.VERBS)
          .add(
              world(
                  "defaults",
                  MAX_TERMINAL_RADIUS,
                  DEFAULT_TERMINAL_ACCESS_MODE,
                  QUICK_STACK_RADIUS))
          .add(world("sorting", SORT_ORDERING, SORT_BUTTON_ENABLED))
          .add(
              world(
                  "features",
                  QUICK_STACK_ENABLED,
                  DEPOSIT_ALL_SKIPS_HOTBAR,
                  NEAR_CAPACITY_WARNING_PERCENT))
          .add(world("containers", CONTAINER_ELIGIBILITY_OVERRIDES))
          .add(
              world(
                  "performance",
                  EXPENSIVE_OPERATION_COOLDOWN_TICKS,
                  MOVES_PER_TICK_BUDGET,
                  LARGE_OPERATION_CONTAINERS))
          .add(
              ConfigSection.client(
                      "display",
                      SORT_BUTTON_VISIBLE,
                      SCREEN_BUTTON_ANCHOR,
                      LOCKED_SLOT_TINT_VISIBLE)
                  .jsonKey(""))
          .build();

  private TotalStorageConfig() {}

  private static ConfigSection world(String id, Setting<?>... settings) {
    return ConfigSection.world(id, settings).jsonKey("");
  }
}
