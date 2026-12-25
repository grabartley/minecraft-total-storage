package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.StorageProviderResolver;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class ContainerRoleServiceTest {
  private final PlacedTerminal placed = new PlacedTerminal();
  private final SimpleInventory near = new SimpleInventory(9);
  private final SimpleInventory far = new SimpleInventory(27);
  private final Map<BlockPos, SimpleInventory> inventories =
      Map.of(PlacedTerminal.CONTAINER, near, PlacedTerminal.OTHER_CONTAINER, far);
  private final ContainerRoleService roles =
      new ContainerRoleService(
          new StorageProviderResolver(
              (world, pos) -> InventoryStorage.of(inventories.get(pos), null)));

  @AfterEach
  void close() {
    placed.close();
  }

  @Test
  void aContainerIsGeneralUntilTheOwnerGivesItARole() {
    assertEquals(ContainerRole.GENERAL, role());

    assertEquals(RoleChangeOutcome.CHANGED, assign(placed.owner(), ContainerRole.EXCLUDED));
    assertEquals(ContainerRole.EXCLUDED, role());

    assertEquals(RoleChangeOutcome.CHANGED, assign(placed.owner(), null));
    assertEquals(ContainerRole.GENERAL, role());
  }

  @Test
  void aStrangerCannotChangeARole() {
    assertEquals(RoleChangeOutcome.DENIED, assign(placed.stranger(), ContainerRole.EXCLUDED));
    placed.assertNothingWritten();
  }

  @Test
  void aRowDescribesWhatItsContainerIsAndHolds() {
    near.setStack(0, new ItemStack(Items.DIAMOND, 3));
    near.setStack(1, new ItemStack(Items.COBBLESTONE, 40));
    near.setStack(4, new ItemStack(Items.COBBLESTONE, 10));
    placed.configure(
        settings ->
            settings
                .withTag("ores")
                .withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.FILTERED)
                .withContainerFilter(
                    PlacedTerminal.CONTAINER, ContainerFilter.ofTags("ores", "deleted")));

    assertEquals(
        new ContainerRoleEntry(
            PlacedTerminal.CONTAINER,
            "",
            ContainerRole.FILTERED,
            List.of("ores"),
            Optional.of(ItemVariant.of(Items.COBBLESTONE)),
            2,
            53L,
            3,
            9,
            1.0),
        roles.containers(placed.world(), PlacedTerminal.TERMINAL).get(0));
  }

  @Test
  void everyContainerIsListedNearestFirst() {
    assertEquals(
        List.of(PlacedTerminal.CONTAINER, PlacedTerminal.OTHER_CONTAINER),
        roles.containers(placed.world(), PlacedTerminal.TERMINAL).stream()
            .map(ContainerRoleEntry::container)
            .toList());
  }

  @Test
  void theTallyCountsEachContainerUnderItsRole() {
    placed.configure(
        settings -> settings.withContainerRole(PlacedTerminal.CONTAINER, ContainerRole.EXCLUDED));

    assertEquals(new RoleTally(1, 0, 1), roles.tally(placed.world(), PlacedTerminal.TERMINAL));
  }

  @Test
  void aTerminalWithNoPowerListsNoContainers() {
    placed.stopNetwork();

    assertEquals(List.of(), roles.containers(placed.world(), PlacedTerminal.TERMINAL));
  }

  private ContainerRole role() {
    return roles.roleOf(placed.world(), PlacedTerminal.TERMINAL, PlacedTerminal.CONTAINER);
  }

  private RoleChangeOutcome assign(ServerPlayerEntity player, ContainerRole role) {
    return roles.assign(
        placed.world(),
        PlacedTerminal.TERMINAL,
        TerminalCaller.of(player),
        PlacedTerminal.CONTAINER,
        role);
  }
}
