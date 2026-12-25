package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.Objects;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class ContainerRoleEviction {
  private final ServerWorld world;
  private final BlockPos terminal;

  public ContainerRoleEviction(ServerWorld world, BlockPos terminal) {
    this.world = Objects.requireNonNull(world, "world");
    this.terminal = Objects.requireNonNull(terminal, "terminal").toImmutable();
  }

  public boolean containerRemoved(StorageOrigin origin) {
    if (!world.getRegistryKey().equals(origin.worldKey())) {
      return false;
    }
    return forget(origin.pos());
  }

  private boolean forget(BlockPos container) {
    if (!world.getChunkManager().isChunkLoaded(terminal.getX() >> 4, terminal.getZ() >> 4)) {
      return false;
    }
    final TerminalBlockEntity blockEntity = TerminalLookup.at(world, terminal).orElse(null);
    if (blockEntity == null) {
      return false;
    }
    final TerminalSettings settings = blockEntity.settings();
    final TerminalSettings forgotten = settings.forgetContainer(container);
    if (forgotten.equals(settings)) {
      return false;
    }
    blockEntity.setSettings(forgotten);
    return true;
  }
}
