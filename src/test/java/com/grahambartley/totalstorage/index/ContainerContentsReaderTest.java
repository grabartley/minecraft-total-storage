package com.grahambartley.totalstorage.index;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.storage.StorageProviderResolver;
import java.util.Map;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.text.Text;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class ContainerContentsReaderTest {
  @Test
  void slotsHoldingTheSameItemAreAddedTogether() {
    assertEquals(
        Map.of(
            ItemVariant.of(Items.COBBLESTONE), 80L,
            ItemVariant.of(Items.DIAMOND), 5L),
        read(
            TestOrigins.OVERWORLD,
            new ItemStack(Items.COBBLESTONE, 64),
            ItemStack.EMPTY,
            new ItemStack(Items.DIAMOND, 5),
            new ItemStack(Items.COBBLESTONE, 16)));
  }

  @Test
  void itemsDifferingOnlyByComponentsStaySeparate() {
    final ItemStack plain = new ItemStack(Items.DIAMOND_SWORD);
    final ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
    named.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Sting"));

    assertEquals(
        Map.of(ItemVariant.of(plain), 1L, ItemVariant.of(named), 1L),
        read(TestOrigins.OVERWORLD, plain, named));
  }

  @Test
  void aContainerInAnotherWorldReadsAsEmpty() {
    assertEquals(Map.of(), read(TestOrigins.NETHER, new ItemStack(Items.DIAMOND, 5)));
  }

  private static Map<ItemVariant, Long> read(RegistryKey<World> worldKey, ItemStack... stacks) {
    final World world = mock(World.class);
    when(world.getRegistryKey()).thenReturn(worldKey);
    final StorageProviderResolver resolver =
        new StorageProviderResolver(
            (from, pos) -> InventoryStorage.of(new SimpleInventory(stacks), null));

    return new ContainerContentsReader(world, resolver).apply(TestOrigins.at(0));
  }
}
