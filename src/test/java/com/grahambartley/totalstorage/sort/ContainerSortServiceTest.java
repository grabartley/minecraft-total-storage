package com.grahambartley.totalstorage.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.SortOrdering;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.lock.LockedSlots;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.FurnaceScreenHandler;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class ContainerSortServiceTest {
  private static final int SYNC_ID = 3;

  private final ServerPlayerEntity player = mock(ServerPlayerEntity.class);
  private final Inventory chest = new SimpleInventory(27);
  private final ContainerSortService sorting = new ContainerSortService();
  private final MockedStatic<WorldSettings> settings = mockStatic(WorldSettings.class);
  private PlayerInventory inventory;

  @AfterEach
  void restoreSettings() {
    settings.close();
  }

  @BeforeEach
  void openTheChest() {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.SORT_ORDERING))
        .thenReturn(SortOrdering.REGISTRY_ID);
    inventory = new PlayerInventory(player);
    when(player.getInventory()).thenReturn(inventory);
    when(player.getAttachedOrElse(any(), any())).thenReturn(LockedSlots.empty());
    player.currentScreenHandler =
        GenericContainerScreenHandler.createGeneric9x3(SYNC_ID, inventory, chest);
  }

  @Test
  void aRequestFromNobodyIsRefused() {
    assertEquals(SortOutcome.NO_OPEN_SCREEN, sorting.sort(null, SYNC_ID));
  }

  @Test
  void aRequestNamingAScreenThePlayerDoesNotHaveOpenIsRefused() {
    chest.setStack(5, new ItemStack(Items.COBBLESTONE, 20));

    assertEquals(SortOutcome.NO_OPEN_SCREEN, sorting.sort(player, SYNC_ID + 1));
    assertEquals(20, chest.getStack(5).getCount());
  }

  @Test
  void aScreenWhoseSlotsMeanSomethingIsRefusedAndLeftAsItWas() {
    Inventory furnace = new SimpleInventory(3);
    furnace.setStack(1, new ItemStack(Items.COAL, 3));
    player.currentScreenHandler =
        new FurnaceScreenHandler(SYNC_ID, inventory, furnace, new ArrayPropertyDelegate(4));

    assertEquals(SortOutcome.SCREEN_NOT_SORTABLE, sorting.sort(player, SYNC_ID));
    assertTrue(furnace.getStack(1).isOf(Items.COAL));
  }

  @Test
  void anEmptyContainerHasNothingToSort() {
    assertEquals(SortOutcome.NOTHING_TO_SORT, sorting.sort(player, SYNC_ID));
  }

  @Test
  void aSortedContainerIsLeftAsItWas() {
    chest.setStack(0, new ItemStack(Items.COBBLESTONE, 12));

    assertEquals(SortOutcome.ALREADY_SORTED, sorting.sort(player, SYNC_ID));
    assertEquals(12, chest.getStack(0).getCount());
  }

  @ParameterizedTest
  @CsvSource({"true, NOTHING_TO_SORT", "false, NOT_OFFERED"})
  void theSortButtonOnlyWorksWhileTheServerOffersIt(boolean enabled, SortOutcome expected) {
    settings
        .when(() -> WorldSettings.value(TotalStorageConfig.SORT_BUTTON_ENABLED))
        .thenReturn(enabled);

    assertEquals(expected, sorting.sortFromButton(player, SYNC_ID));
  }
}
