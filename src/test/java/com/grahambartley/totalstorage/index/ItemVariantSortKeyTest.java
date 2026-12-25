package com.grahambartley.totalstorage.index;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class ItemVariantSortKeyTest {
  @Test
  void itemsOrderByTheirRegistryIdentifier() {
    final List<Item> ordered =
        Stream.of(Items.TORCH, Items.DIAMOND, Items.COBBLESTONE)
            .map(item -> new NetworkIndexEntry<>(ItemVariant.of(item), 1L, List.of()))
            .sorted(NetworkIndexEntry.byKey(new ItemVariantSortKey()))
            .map(entry -> entry.variant().getItem())
            .toList();

    assertEquals(List.of(Items.COBBLESTONE, Items.DIAMOND, Items.TORCH), ordered);
  }
}
