package com.grahambartley.totalstorage.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.tag.NetworkTagLookup;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import com.grahambartley.totalstorage.tag.PresetTag;
import com.grahambartley.totalstorage.tag.PresetTagResolver;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class NetworkFilterCandidatesTest {
  private static final String COBBLESTONE = "minecraft:cobblestone";
  private static final String STONE = PresetTag.STONE.id();

  private final PresetTagResolver presets = mock(PresetTagResolver.class);

  @BeforeEach
  void fileTheVanillaItems() {
    when(presets.resolve(Items.COBBLESTONE)).thenReturn(Set.of(PresetTag.STONE));
    when(presets.resolve(Items.DIAMOND)).thenReturn(Set.of(PresetTag.ORES_AND_MINERALS));
  }

  static List<Arguments> networks() {
    return List.of(
        Arguments.of(NetworkTagSet.defaults(), Set.of(STONE)),
        Arguments.of(filedUnder("castle"), Set.of(STONE, "castle")),
        Arguments.of(filedUnder("castle", "keep"), Set.of(STONE, "castle", "keep")));
  }

  @ParameterizedTest
  @MethodSource("networks")
  void anItemCarriesEveryTagTheNetworkFiledItUnderBesideItsPresets(
      NetworkTagSet tags, Set<String> expected) {
    FilterCandidate candidate = candidate(tags, Items.COBBLESTONE);

    assertEquals(COBBLESTONE, candidate.identifier());
    assertEquals(expected, candidate.tags());
  }

  @Test
  void anItemNobodyFiledCarriesItsPresetsAlone() {
    assertEquals(
        Set.of(PresetTag.ORES_AND_MINERALS.id()),
        candidate(filedUnder("castle"), Items.DIAMOND).tags());
  }

  private FilterCandidate candidate(NetworkTagSet tags, Item item) {
    return new NetworkFilterCandidates(
            new FilterCandidateFactory(presets), new NetworkTagLookup(tags))
        .of(ItemVariant.of(item));
  }

  private static NetworkTagSet filedUnder(String... tags) {
    NetworkTagSet filed = NetworkTagSet.defaults();
    for (String tag : tags) {
      filed = filed.withCustomTag(tag).withItem(tag, COBBLESTONE);
    }
    return filed;
  }
}
