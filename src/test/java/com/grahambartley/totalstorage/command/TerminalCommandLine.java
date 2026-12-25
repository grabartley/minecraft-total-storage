package com.grahambartley.totalstorage.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.access.TerminalAccessService;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.server.command.CommandOutput;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;

final class TerminalCommandLine {
  static final ServerPlayerEntity CONSOLE = null;

  private final CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
  private final CommandOutput output = mock(CommandOutput.class);
  private final List<String> replies = new ArrayList<>();
  private final PlacedTerminal placed;

  TerminalCommandLine(PlacedTerminal placed) {
    this.placed = placed;
    TotalStorageCommand.register(dispatcher);
    when(output.shouldReceiveFeedback()).thenReturn(true);
    when(output.shouldTrackOutput()).thenReturn(true);
    recordRepliesTo(output);
  }

  int run(ServerPlayerEntity asking, String command) {
    return runAt(PlacedTerminal.TERMINAL, asking, command);
  }

  int runAt(BlockPos terminal, ServerPlayerEntity asking, String command) {
    replies.clear();
    try {
      return dispatcher.execute(
          String.join(
              " ",
              "totalstorage terminal",
              Integer.toString(terminal.getX()),
              Integer.toString(terminal.getY()),
              Integer.toString(terminal.getZ()),
              command),
          sourceFor(asking));
    } catch (final CommandSyntaxException unreadable) {
      throw new AssertionError(command, unreadable);
    }
  }

  void assertReplies(Text... expected) {
    assertEquals(Arrays.stream(expected).map(Text::getString).toList(), replies);
  }

  private ServerCommandSource sourceFor(ServerPlayerEntity asking) {
    final int level =
        asking == null
            ? TerminalAccessService.OPERATOR_LEVEL
            : placed.server().getPermissionLevel(asking.getGameProfile());
    if (asking != null) {
      recordRepliesTo(asking);
    }
    return new ServerCommandSource(
        output,
        Vec3d.ZERO,
        Vec2f.ZERO,
        placed.world(),
        level,
        "",
        Text.empty(),
        placed.server(),
        asking);
  }

  private void recordRepliesTo(CommandOutput listener) {
    doAnswer(call -> replies.add(call.<Text>getArgument(0).getString()))
        .when(listener)
        .sendMessage(any());
  }
}
