package com.grahambartley.totalstorage.command;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.registry.Registries;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class EligibilityCommand {
  private static final String BLOCK = "block";
  private static final String ELIGIBLE = "eligible";

  private EligibilityCommand() {}

  static LiteralArgumentBuilder<ServerCommandSource> node() {
    return CommandManager.literal("eligibility")
        .executes(EligibilityCommand::list)
        .then(CommandManager.literal("list").executes(EligibilityCommand::list))
        .then(
            CommandManager.literal("set")
                .requires(TotalStorageCommand::isOperator)
                .then(
                    blockArgument()
                        .then(
                            CommandManager.argument(ELIGIBLE, BoolArgumentType.bool())
                                .executes(EligibilityCommand::set))))
        .then(
            CommandManager.literal("clear")
                .requires(TotalStorageCommand::isOperator)
                .then(CommandManager.literal("all").executes(EligibilityCommand::clearAll))
                .then(blockArgument().executes(EligibilityCommand::clear)));
  }

  private static RequiredArgumentBuilder<ServerCommandSource, Identifier> blockArgument() {
    return CommandManager.argument(BLOCK, IdentifierArgumentType.identifier())
        .suggests(
            (context, builder) ->
                CommandSource.suggestIdentifiers(Registries.BLOCK.getIds(), builder));
  }

  private static int list(CommandContext<ServerCommandSource> context) {
    final ServerCommandSource source = context.getSource();
    final Map<Identifier, Boolean> overrides = overrides();
    if (overrides.isEmpty()) {
      source.sendFeedback(CommandMessages::eligibilityEmpty, false);
      return 1;
    }
    source.sendFeedback(CommandMessages::eligibilityHeader, false);
    overrides.forEach(
        (blockId, eligible) ->
            source.sendFeedback(() -> CommandMessages.eligibilityLine(blockId, eligible), false));
    return overrides.size();
  }

  private static int set(CommandContext<ServerCommandSource> context) {
    final Identifier blockId = blockIdOf(context);
    final boolean eligible = BoolArgumentType.getBool(context, ELIGIBLE);
    final Map<Identifier, Boolean> updated = new HashMap<>(overrides());
    updated.put(blockId, eligible);
    return apply(context, updated, CommandMessages.eligibilitySet(blockId, eligible));
  }

  private static int clear(CommandContext<ServerCommandSource> context) {
    final Identifier blockId = blockIdOf(context);
    final Map<Identifier, Boolean> updated = new HashMap<>(overrides());
    if (updated.remove(blockId) == null) {
      context.getSource().sendError(CommandMessages.eligibilityNotOverridden(blockId));
      return 0;
    }
    return apply(context, updated, CommandMessages.eligibilityCleared(blockId));
  }

  private static int clearAll(CommandContext<ServerCommandSource> context) {
    return apply(context, Map.of(), CommandMessages.everyEligibilityCleared());
  }

  private static int apply(
      CommandContext<ServerCommandSource> context, Map<Identifier, Boolean> updated, Text success) {
    final ServerCommandSource source = context.getSource();
    final Optional<Text> refusal =
        WorldSettings.set(
            source, TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES, Map.copyOf(updated));
    if (refusal.isPresent()) {
      source.sendError(refusal.get());
      return 0;
    }
    source.sendFeedback(() -> success, false);
    return 1;
  }

  private static Map<Identifier, Boolean> overrides() {
    return WorldSettings.value(TotalStorageConfig.CONTAINER_ELIGIBILITY_OVERRIDES);
  }

  private static Identifier blockIdOf(CommandContext<ServerCommandSource> context) {
    return IdentifierArgumentType.getIdentifier(context, BLOCK);
  }
}
