package com.grahambartley.totalstorage.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.config.SortOrdering;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.transaction.NetworkTransactions;
import com.grahambartley.totalstorage.transaction.TransactionRunner;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BrewingStandBlockEntity;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.MockedStatic;

@ExtendWith(MinecraftBootstrap.class)
class StorageSortTest {
  private final StorageSort sorting = new StorageSort();
  private final MockedStatic<NetworkTransactions> transactions =
      mockStatic(NetworkTransactions.class);

  @BeforeEach
  void runOnTheServerThread() {
    transactions.when(NetworkTransactions::runner).thenReturn(new TransactionRunner(() -> true));
  }

  @AfterEach
  void restoreTransactions() {
    transactions.close();
  }

  @Test
  void partStacksAreGatheredIntoTheFirstSlot() {
    Inventory barrel = barrelWithPartStacks();

    StorageSortResult result = sort(barrel, ContainerRole.GENERAL);

    assertEquals(StorageSortOutcome.SORTED, result.outcome());
    assertEquals(1, result.stacksMerged());
    assertEquals(50, barrel.getStack(0).getCount());
    assertEquals(50, barrel.count(Items.COBBLESTONE));
  }

  @Test
  void aSortedContainerIsNotRearrangedAgain() {
    Inventory barrel = barrelWithPartStacks();
    sort(barrel, ContainerRole.GENERAL);

    assertEquals(StorageSortOutcome.ALREADY_SORTED, sort(barrel, ContainerRole.GENERAL).outcome());
    assertEquals(50, barrel.getStack(0).getCount());
  }

  @Test
  void anEmptyContainerHasNothingToSort() {
    assertEquals(
        StorageSortOutcome.EMPTY, sort(new SimpleInventory(27), ContainerRole.GENERAL).outcome());
  }

  @Test
  void anExcludedContainerIsLeftAsItWas() {
    Inventory barrel = barrelWithPartStacks();

    assertEquals(StorageSortOutcome.EXCLUDED, sort(barrel, ContainerRole.EXCLUDED).outcome());
    assertEquals(20, barrel.getStack(2).getCount());
    assertEquals(30, barrel.getStack(7).getCount());
  }

  private static List<Named<Inventory>> containersWithSlotsForOneKindOfItem() {
    return List.of(
        Named.of(
            "furnace", new FurnaceBlockEntity(BlockPos.ORIGIN, Blocks.FURNACE.getDefaultState())),
        Named.of(
            "brewing stand",
            new BrewingStandBlockEntity(BlockPos.ORIGIN, Blocks.BREWING_STAND.getDefaultState())));
  }

  @ParameterizedTest
  @MethodSource("containersWithSlotsForOneKindOfItem")
  void aContainerWhoseSlotsRestrictWhatTheyTakeIsLeftAsItWas(Inventory container) {
    container.setStack(1, new ItemStack(Items.COAL, 8));

    assertEquals(StorageSortOutcome.NOT_SORTABLE, sort(container, ContainerRole.GENERAL).outcome());
    assertTrue(container.getStack(1).isOf(Items.COAL));
    assertEquals(8, container.getStack(1).getCount());
  }

  private static Inventory barrelWithPartStacks() {
    Inventory barrel = new SimpleInventory(27);
    barrel.setStack(2, new ItemStack(Items.COBBLESTONE, 20));
    barrel.setStack(7, new ItemStack(Items.COBBLESTONE, 30));
    return barrel;
  }

  private StorageSortResult sort(Inventory container, ContainerRole role) {
    StorageProvider provider =
        new StorageProvider(mock(StorageOrigin.class), InventoryStorage.of(container, null), role);
    try (Transaction transaction = Transaction.openOuter()) {
      StorageSortResult result =
          sorting.sort(provider, SortComparator.forOrdering(SortOrdering.REGISTRY_ID), transaction);
      transaction.commit();
      return result;
    }
  }
}
