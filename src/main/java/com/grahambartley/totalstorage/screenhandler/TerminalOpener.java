package com.grahambartley.totalstorage.screenhandler;

import com.grahambartley.totalstorage.ModSounds;
import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPos;

public final class TerminalOpener {
  private TerminalOpener() {}

  public static void register() {
    ServerLivingEntityEvents.AFTER_DEATH.register(
        (entity, damageSource) -> {
          if (entity instanceof ServerPlayerEntity player
              && player.currentScreenHandler instanceof TerminalSettingsHost) {
            player.closeHandledScreen();
          }
        });
  }

  public static TerminalOpenState open(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
    final TerminalOpenState state = TerminalOpenGuard.checkForOpening(world, pos, player);
    if (!state.allowed()) {
      report(player, state);
      return state;
    }
    final OptionalInt syncId = player.openHandledScreen(new TerminalScreenFactory(world, pos));
    if (syncId.isEmpty()) {
      return TerminalOpenState.REFUSED;
    }
    TerminalAccessControl.viewers().opened(TerminalAddress.of(world, pos), player.getUuid());
    world.playSound(null, pos, ModSounds.TERMINAL_SCREEN_OPEN, SoundCategory.BLOCKS, 0.5f, 1.0f);
    return state;
  }

  private static void report(PlayerEntity player, TerminalOpenState state) {
    state.refusal().ifPresent(message -> player.sendMessage(message, true));
  }
}
