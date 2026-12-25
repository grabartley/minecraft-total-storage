package com.grahambartley.totalstorage.command;

import com.grahambartley.totalstorage.access.TerminalAccessService;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public final class TotalStorageCommand {
  private TotalStorageCommand() {}

  public static void register() {
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, registryAccess, environment) -> register(dispatcher));
  }

  static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
    dispatcher.register(
        CommandManager.literal(TotalStorageConfig.COMMAND_ROOT)
            .executes(TotalStorageCommand::help)
            .then(
                CommandManager.literal(TotalStorageConfig.COMMAND_GROUP)
                    .then(EligibilityCommand.node()))
            .then(TerminalCommand.node())
            .then(SortCommand.node())
            .then(QuickStackCommand.node()));
  }

  static boolean isOperator(ServerCommandSource source) {
    return source.hasPermissionLevel(TerminalAccessService.OPERATOR_LEVEL);
  }

  private static int help(CommandContext<ServerCommandSource> context) {
    final ServerCommandSource source = context.getSource();
    helpLines().stream()
        .filter(line -> line.shownTo().test(source))
        .forEach(line -> source.sendFeedback(line::text, false));
    return 1;
  }

  static List<HelpLine> helpLines() {
    return List.of(
        HelpLine.of(CommandMessages.helpHeader()),
        HelpLine.of(CommandMessages.helpConfig(), "config"),
        HelpLine.forOperators(CommandMessages.helpConfigEdit(), "config"),
        HelpLine.of(CommandMessages.helpEligibility(), "config eligibility list"),
        HelpLine.forOperators(
            CommandMessages.helpEligibilityEdit(),
            "config eligibility set",
            "config eligibility clear"),
        HelpLine.of(CommandMessages.helpTerminal(), "terminal radius"),
        HelpLine.of(CommandMessages.helpTerminalAccess(), "terminal access"),
        HelpLine.of(CommandMessages.helpTerminalTrust(), "terminal trust", "terminal untrust"),
        HelpLine.of(CommandMessages.helpTerminalInfo(), "terminal info", "terminal rescan"),
        HelpLine.of(CommandMessages.helpTerminalRole(), "terminal role"),
        HelpLine.of(CommandMessages.helpTerminalName(), "terminal name"),
        HelpLine.of(CommandMessages.helpTerminalFilter(), "terminal filter"),
        HelpLine.of(CommandMessages.helpTerminalHighlight(), "terminal highlight"),
        HelpLine.of(TagSetMessages.help(), "terminal tags"),
        HelpLine.of(CommandMessages.helpSort(), "sort"),
        HelpLine.of(CommandMessages.helpQuickStack(), "quickstack"));
  }

  record HelpLine(Text text, Predicate<ServerCommandSource> shownTo, Set<String> commands) {
    static HelpLine of(Text text, String... commands) {
      return new HelpLine(text, source -> true, Set.of(commands));
    }

    static HelpLine forOperators(Text text, String... commands) {
      return new HelpLine(text, TotalStorageCommand::isOperator, Set.of(commands));
    }
  }
}
