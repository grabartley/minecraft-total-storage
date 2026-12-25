package com.grahambartley.totalstorage.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.tag.PresetTag;
import com.grahambartley.totalstorage.tag.PresetTagResolver;
import java.util.EnumSet;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class SortCandidateFactoryTest {
  private final PresetTagResolver presetTags = mock(PresetTagResolver.class);
  private final SortCandidateFactory factory = new SortCandidateFactory(presetTags);

  private static List<Arguments> items() {
    return List.of(
        Arguments.of(Items.COBBLESTONE, "minecraft:cobblestone", "Cobblestone", 64),
        Arguments.of(Items.ENDER_PEARL, "minecraft:ender_pearl", "Ender Pearl", 16),
        Arguments.of(Items.DIAMOND_SWORD, "minecraft:diamond_sword", "Diamond Sword", 1));
  }

  @ParameterizedTest
  @MethodSource("items")
  void aCandidateDescribesTheItemAndHowManyAreHeld(
      Item item, String identifier, String name, int stackLimit) {
    EnumSet<PresetTag> filedUnder = EnumSet.of(PresetTag.STONE);
    when(presetTags.resolve(item)).thenReturn(filedUnder);

    assertEquals(
        new SortCandidate(filedUnder, identifier, "", name, 300L, stackLimit),
        factory.of(ItemVariant.of(item), 300L));
  }

  @Test
  void stacksDifferingByAComponentValueKeyDifferently() {
    assertNotEquals(keyOf(sword("Sting", 1)), keyOf(sword("Glamdring", 1)));
  }

  @Test
  void theKeyIgnoresTheOrderTheComponentsWereSetIn() {
    ItemStack damageFirst = new ItemStack(Items.DIAMOND_SWORD);
    damageFirst.set(DataComponentTypes.DAMAGE, 12);
    damageFirst.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Sting"));

    assertEquals(keyOf(sword("Sting", 12)), keyOf(damageFirst));
  }

  @Test
  void aRemovedComponentKeysApartFromOneThatWasNeverSet() {
    ItemStack removed = new ItemStack(Items.DIAMOND_SWORD);
    removed.remove(DataComponentTypes.MAX_DAMAGE);

    assertFalse(keyOf(removed).isEmpty());
  }

  private String keyOf(ItemStack stack) {
    return factory.of(ItemVariant.of(stack), 1L).componentsKey();
  }

  private static ItemStack sword(String name, int damage) {
    ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
    stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal(name));
    stack.set(DataComponentTypes.DAMAGE, damage);
    return stack;
  }
}
