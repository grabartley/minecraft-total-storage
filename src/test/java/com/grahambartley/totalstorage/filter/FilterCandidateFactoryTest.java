package com.grahambartley.totalstorage.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.tag.PresetTag;
import com.grahambartley.totalstorage.tag.PresetTagResolver;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MinecraftBootstrap.class)
class FilterCandidateFactoryTest {
  private final PresetTagResolver presets = mock(PresetTagResolver.class);
  private final FilterCandidateFactory factory = new FilterCandidateFactory(presets);

  @Test
  void aVariantCarriesWhatSearchReadsAndThePresetsItIsFiledUnder() {
    when(presets.resolve(Items.DIAMOND_PICKAXE))
        .thenReturn(Set.of(PresetTag.TOOLS, PresetTag.ORES_AND_MINERALS));

    FilterCandidate candidate = factory.of(ItemVariant.of(Items.DIAMOND_PICKAXE));

    assertEquals("minecraft:diamond_pickaxe", candidate.identifier());
    assertEquals("minecraft", candidate.modId());
    assertEquals("diamond pickaxe", candidate.displayName());
    assertEquals(Set.of("tools", "ores_and_minerals"), candidate.tags());
  }

  @Test
  void anItemUnderNoPresetStillFlattensRatherThanFailing() {
    when(presets.resolve(Items.BEDROCK)).thenReturn(Set.of());

    FilterCandidate candidate = factory.of(ItemVariant.of(Items.BEDROCK));

    assertEquals("minecraft:bedrock", candidate.identifier());
    assertEquals(Set.of(), candidate.tags());
  }
}
