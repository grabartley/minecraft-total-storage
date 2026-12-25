package com.grahambartley.totalstorage.screenhandler;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.access.TerminalAccessControl;
import com.grahambartley.totalstorage.filter.FuzzySearchAttachment;
import com.grahambartley.totalstorage.index.NetworkIndex;
import com.grahambartley.totalstorage.index.NetworkIndexEntry;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.server.network.ServerPlayerEntity;

public final class OpenTerminalScreen {
  private OpenTerminalScreen() {}

  public static TerminalScreenHandler shownTo(ServerPlayerEntity player) {
    final TerminalScreenHandler screen =
        new TerminalScreenHandler(
            PlacedTerminal.SYNC_ID,
            mock(PlayerInventory.class),
            new TerminalOpenData(
                PlacedTerminal.TERMINAL, 8, TerminalPermission.USE, NetworkTagSet.defaults()));
    player.currentScreenHandler = screen;
    fuzzySearch(player, false);
    TerminalAccessControl.viewers().opened(PlacedTerminal.ADDRESS, player.getUuid());
    return screen;
  }

  public static void fuzzySearch(ServerPlayerEntity player, boolean on) {
    when(player.getAttachedOrElse(eq(FuzzySearchAttachment.TYPE), anyBoolean())).thenReturn(on);
  }

  @SuppressWarnings("unchecked")
  public static void stock(PlacedTerminal placed, ItemVariant... held) {
    final List<NetworkIndexEntry<ItemVariant>> entries =
        Stream.of(held)
            .map(
                variant ->
                    new NetworkIndexEntry<>(
                        variant,
                        8L,
                        List.of(
                            new StorageOrigin(PlacedTerminal.OVERWORLD, PlacedTerminal.CONTAINER))))
            .toList();
    final NetworkIndex<ItemVariant> index = mock(NetworkIndex.class);
    when(index.entries()).thenReturn(entries);
    when(index.variantCount()).thenReturn(entries.size());
    when(placed.network().index()).thenReturn(index);
  }
}
