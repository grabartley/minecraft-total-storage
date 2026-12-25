package com.grahambartley.totalstorage.tag;

import com.grahambartley.totalstorage.TotalStorage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public final class PresetTagResolver {
  private static final String TAG_PREFIX = "preset/";

  private static final Map<PresetTag, TagKey<Item>> TAGS = createTags();

  public Set<PresetTag> resolve(Item item) {
    RegistryEntry<Item> entry = Registries.ITEM.getEntry(item);
    List<PresetTag> matched = new ArrayList<>();
    for (Map.Entry<PresetTag, TagKey<Item>> preset : TAGS.entrySet()) {
      if (entry.isIn(preset.getValue())) {
        matched.add(preset.getKey());
      }
    }
    if (item.getComponents().contains(DataComponentTypes.FOOD)) {
      matched.add(PresetTag.FOOD);
    }
    return PresetTag.assign(matched);
  }

  private static Map<PresetTag, TagKey<Item>> createTags() {
    EnumMap<PresetTag, TagKey<Item>> tags = new EnumMap<>(PresetTag.class);
    for (PresetTag preset : PresetTag.all()) {
      if (preset != PresetTag.FALLBACK) {
        tags.put(preset, tagFor(preset));
      }
    }
    return Collections.unmodifiableMap(tags);
  }

  private static TagKey<Item> tagFor(PresetTag preset) {
    return TagKey.of(
        RegistryKeys.ITEM, Identifier.of(TotalStorage.MOD_ID, TAG_PREFIX + preset.id()));
  }
}
