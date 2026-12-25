package com.grahambartley.totalstorage.tag;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.List;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class PresetTagResolverTest {
  private final PresetTagResolver resolver = new PresetTagResolver();

  static List<Arguments> itemsNoTagLists() {
    return List.of(
        Arguments.of(Items.COOKED_BEEF, PresetTag.FOOD),
        Arguments.of(Items.ROTTEN_FLESH, PresetTag.FOOD),
        Arguments.of(Items.HONEY_BOTTLE, PresetTag.FOOD),
        Arguments.of(Items.BEDROCK, PresetTag.FALLBACK));
  }

  @ParameterizedTest
  @MethodSource("itemsNoTagLists")
  void anItemNoTagListsIsFoodWhenItCanBeEatenAndTheFallbackOtherwise(
      Item item, PresetTag expected) {
    assertEquals(Set.of(expected), resolver.resolve(item));
  }
}
