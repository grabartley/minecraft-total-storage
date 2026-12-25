package com.grahambartley.totalstorage.gametest;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.SortOrdering;
import com.grahambartley.totalstorage.config.TerminalAccessMode;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Identifier;

public final class TotalStorageCommandGameTest implements FabricGameTest {
  private static final int TICK_LIMIT = 20;
  private static final int NOT_A_COMMAND = -1;
  private static final Identifier FURNACE = Identifier.ofVanilla("furnace");

  private static final List<Change<?>> CHANGES =
      List.of(
          new Change<>("maxTerminalRadius", TotalStorageConfig.MAX_TERMINAL_RADIUS, "24", 24),
          new Change<>(
              "defaultTerminalAccessMode",
              TotalStorageConfig.DEFAULT_TERMINAL_ACCESS_MODE,
              "open",
              TerminalAccessMode.OPEN),
          new Change<>("quickStackRadius", TotalStorageConfig.QUICK_STACK_RADIUS, "12", 12),
          new Change<>(
              "sortOrdering",
              TotalStorageConfig.SORT_ORDERING,
              "display_name",
              SortOrdering.DISPLAY_NAME),
          new Change<>("sortButtonEnabled", TotalStorageConfig.SORT_BUTTON_ENABLED, "false", false),
          new Change<>("quickStackEnabled", TotalStorageConfig.QUICK_STACK_ENABLED, "false", false),
          new Change<>(
              "depositAllSkipsHotbar", TotalStorageConfig.DEPOSIT_ALL_SKIPS_HOTBAR, "true", true),
          new Change<>(
              "nearCapacityWarningPercent",
              TotalStorageConfig.NEAR_CAPACITY_WARNING_PERCENT,
              "75",
              75),
          new Change<>(
              "containerEligibilityOverrides",
              TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES,
              "minecraft:furnace=true",
              Map.of(FURNACE, true)),
          new Change<>(
              "expensiveOperationCooldownTicks",
              TotalStorageConfig.EXPENSIVE_OPERATION_COOLDOWN_TICKS,
              "33",
              33),
          new Change<>("movesPerTickBudget", TotalStorageConfig.MOVES_PER_TICK_BUDGET, "128", 128),
          new Change<>(
              "largeOperationContainers", TotalStorageConfig.LARGE_OPERATION_CONTAINERS, "5", 5));

  @GameTest(
      templateName = FabricGameTest.EMPTY_STRUCTURE,
      batchId = "command-full-root",
      tickLimit = TICK_LIMIT)
  public void theConsoleReadsSetsAndResetsEverySetting(TestContext context) {
    readSetAndResetEverySetting(context, "totalstorage");
  }

  @GameTest(
      templateName = FabricGameTest.EMPTY_STRUCTURE,
      batchId = "command-short-root",
      tickLimit = TICK_LIMIT)
  public void theShortNameReadsSetsAndResetsEverySetting(TestContext context) {
    readSetAndResetEverySetting(context, "ts");
  }

  @GameTest(
      templateName = FabricGameTest.EMPTY_STRUCTURE,
      batchId = "command-eligibility",
      tickLimit = TICK_LIMIT)
  public void theConsoleForcesAndUnforcesABlock(TestContext context) {
    int forced = runAsConsole(context, "ts config eligibility set minecraft:furnace true");
    Map<Identifier, Boolean> whileForced = overrides();
    int cleared = runAsConsole(context, "ts config eligibility clear minecraft:furnace");
    Map<Identifier, Boolean> afterwards = overrides();

    context.assertTrue(forced > 0, "Forcing a block should report success");
    context.assertEquals(whileForced, Map.of(FURNACE, true), "the blocks forced");
    context.assertTrue(cleared > 0, "Clearing a block should report success");
    context.assertEquals(afterwards, Map.of(), "the blocks left forced");
    context.complete();
  }

  @GameTest(
      templateName = FabricGameTest.EMPTY_STRUCTURE,
      batchId = "command-player",
      tickLimit = TICK_LIMIT)
  public void aPlayerReadsSettingsAndIsNotOfferedTheEdits(TestContext context) {
    for (String readable : List.of("list", "get quickStackRadius", "eligibility list")) {
      context.assertTrue(
          runAsPlayer(context, "ts config " + readable) > 0, readable + " should be open to all");
    }
    for (String edit :
        List.of(
            "set quickStackRadius 12",
            "reset quickStackRadius",
            "reset all",
            "eligibility set minecraft:furnace true",
            "eligibility clear all")) {
      context.assertEquals(
          runAsPlayer(context, "ts config " + edit), NOT_A_COMMAND, "the answer to " + edit);
    }
    context.complete();
  }

  private static void readSetAndResetEverySetting(TestContext context, String root) {
    for (Change<?> change : CHANGES) {
      String key = change.name();
      int set = runAsConsole(context, root + " config set " + key + " " + change.typed());
      int read = runAsConsole(context, root + " config get " + key);
      Object live = WorldSettings.value(change.setting());
      int reset = runAsConsole(context, root + " config reset " + key);
      Object afterwards = WorldSettings.value(change.setting());

      context.assertTrue(set > 0, "Setting " + key + " should report success");
      context.assertTrue(read > 0, "Reading " + key + " should report success");
      context.assertEquals(live, change.expected(), key);
      context.assertTrue(reset > 0, "Resetting " + key + " should report success");
      context.assertEquals(afterwards, change.setting().defaultValue(), key + " after a reset");
    }
    context.complete();
  }

  private static Map<Identifier, Boolean> overrides() {
    return WorldSettings.value(TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES);
  }

  private static int runAsConsole(TestContext context, String command) {
    return run(context, context.getWorld().getServer().getCommandSource(), command);
  }

  private static int runAsPlayer(TestContext context, String command) {
    return run(context, context.getWorld().getServer().getCommandSource().withLevel(0), command);
  }

  private static int run(TestContext context, ServerCommandSource source, String command) {
    try {
      return context
          .getWorld()
          .getServer()
          .getCommandManager()
          .getDispatcher()
          .execute(command, source);
    } catch (CommandSyntaxException unknown) {
      return NOT_A_COMMAND;
    }
  }

  private record Change<T>(String name, Setting<T> setting, String typed, T expected) {}
}
