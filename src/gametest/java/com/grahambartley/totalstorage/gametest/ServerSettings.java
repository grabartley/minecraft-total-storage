package com.grahambartley.totalstorage.gametest;

import com.grahambartley.shared.config.api.Setting;
import com.grahambartley.shared.config.api.WorldSettings;
import net.minecraft.server.world.ServerWorld;

final class ServerSettings {
  private ServerSettings() {}

  static <T> void change(ServerWorld world, Setting<T> setting, T value) {
    WorldSettings.set(world.getServer(), setting, value)
        .ifPresent(
            reason -> {
              throw new IllegalArgumentException(reason.getString());
            });
  }

  static <T> void restore(ServerWorld world, Setting<T> setting) {
    change(world, setting, setting.defaultValue());
  }
}
