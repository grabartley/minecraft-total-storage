package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.storage.StorageProviderResolver;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class NetworkCapacityServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final StorageProviderResolver resolver = mock(StorageProviderResolver.class);
  private final NetworkCapacityService capacities = new NetworkCapacityService(resolver);

  @BeforeEach
  void fillTwoContainers() {
    holds(PlacedTerminal.CONTAINER, 5, 5);
    holds(PlacedTerminal.OTHER_CONTAINER, 9, 2);
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void theRoomOfEveryContainerIsAddedUp() {
    assertEquals(new NetworkCapacity(7, 14), measure());
  }

  @Test
  void anExcludedContainerIsLeftOutOfTheMeasurement() {
    assign(PlacedTerminal.OTHER_CONTAINER, ContainerRole.EXCLUDED);

    assertEquals(new NetworkCapacity(5, 5), measure());
  }

  @Test
  void theRoomIsKeptApartByRole() {
    assign(PlacedTerminal.OTHER_CONTAINER, ContainerRole.FILTERED);

    assertEquals(
        Map.of(
            ContainerRole.GENERAL, new NetworkCapacity(5, 5),
            ContainerRole.FILTERED, new NetworkCapacity(2, 9)),
        capacities.measureByRole(placed.world(), PlacedTerminal.TERMINAL));
  }

  @Test
  void aContainerThatCannotBeReadContributesNothing() {
    when(resolver.resolve(any(), eq(PlacedTerminal.CONTAINER), any())).thenReturn(Optional.empty());

    assertEquals(new NetworkCapacity(2, 9), measure());
  }

  @Test
  void aTerminalRunningNoNetworkHasNothingToMeasure() {
    placed.stopNetwork();

    assertEquals(NetworkCapacity.EMPTY, measure());
  }

  private NetworkCapacity measure() {
    return capacities.measure(placed.world(), PlacedTerminal.TERMINAL);
  }

  private void assign(BlockPos container, ContainerRole role) {
    placed.configure(settings -> settings.withContainerRole(container, role));
  }

  private void holds(BlockPos container, int slots, int filled) {
    final SimpleInventory inventory = new SimpleInventory(slots);
    for (int slot = 0; slot < filled; slot++) {
      inventory.setStack(slot, new ItemStack(Items.DIAMOND));
    }
    final StorageOrigin origin = new StorageOrigin(PlacedTerminal.OVERWORLD, container);
    when(resolver.resolve(eq(placed.world()), eq(container), any()))
        .thenAnswer(
            call ->
                Optional.of(
                    new StorageProvider(
                        origin, InventoryStorage.of(inventory, null), call.getArgument(2))));
  }
}
