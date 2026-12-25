package com.grahambartley.totalstorage.terminal;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.util.math.BlockPos;

final class SecondTerminal {
  static final BlockPos POSITION = new BlockPos(3, 64, 9);

  private SecondTerminal() {}

  static void placedBy(ServerPlayerEntity owner, PlacedTerminal placed, NetworkTagSet tags) {
    final TerminalBlockEntity block = mock(TerminalBlockEntity.class);
    final TerminalSettings settings =
        TerminalSettings.defaults().withOwner(owner.getUuid()).withTags(tags);
    chunksLoaded(placed, true);
    when(placed.world().getBlockEntity(POSITION)).thenReturn(block);
    when(block.settings()).thenReturn(settings);
    TerminalNetworks.registry()
        .activate(new TerminalAddress(PlacedTerminal.OVERWORLD, POSITION), placed.network());
  }

  static void chunksLoaded(PlacedTerminal placed, boolean loaded) {
    final ServerChunkManager chunks = mock(ServerChunkManager.class);
    when(chunks.isChunkLoaded(anyInt(), anyInt())).thenReturn(loaded);
    when(placed.world().getChunkManager()).thenReturn(chunks);
  }
}
