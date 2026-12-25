package com.grahambartley.totalstorage.screenhandler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.MinecraftServer;
import org.junit.jupiter.api.Test;

class ContainerViewerSyncTest {
  @Test
  void nobodyIsResyncedWhenNoInventoryChanged() {
    MinecraftServer server = mock(MinecraftServer.class);
    assertEquals(0, ContainerViewerSync.resyncAll(server, List.of()));
    assertEquals(0, ContainerViewerSync.resyncAll(server, null));
    verifyNoInteractions(server);
  }

  @Test
  void nobodyIsResyncedWithoutAServer() {
    assertEquals(0, ContainerViewerSync.resyncAll(null, List.of(mock(Inventory.class))));
  }
}
