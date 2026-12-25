package com.grahambartley.totalstorage.sort;

import com.grahambartley.totalstorage.tag.PresetTagResolver;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.component.ComponentChanges;
import net.minecraft.component.ComponentType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

public final class SortCandidateFactory {
  private static final String NO_CHANGES = "";
  private static final String ENTRY_SEPARATOR = ";";
  private static final String VALUE_SEPARATOR = "=";
  private static final String REMOVED = "-";

  private final PresetTagResolver presetTags;

  public SortCandidateFactory() {
    this(new PresetTagResolver());
  }

  public SortCandidateFactory(PresetTagResolver presetTags) {
    this.presetTags = Objects.requireNonNull(presetTags, "presetTags");
  }

  public SortCandidate of(ItemVariant variant, long count) {
    Objects.requireNonNull(variant, "variant");
    final ItemStack stack = variant.toStack();
    return new SortCandidate(
        presetTags.resolve(variant.getItem()),
        Registries.ITEM.getId(variant.getItem()).toString(),
        componentsKey(variant.getComponents()),
        stack.getName().getString(),
        count,
        stack.getMaxCount());
  }

  private static String componentsKey(ComponentChanges changes) {
    if (changes == null || changes.isEmpty()) {
      return NO_CHANGES;
    }
    final List<String> entries = new ArrayList<>(changes.size());
    for (final Map.Entry<ComponentType<?>, Optional<?>> change : changes.entrySet()) {
      entries.add(encode(change.getKey(), change.getValue()));
    }
    return String.join(ENTRY_SEPARATOR, entries.stream().sorted().toList());
  }

  private static String encode(ComponentType<?> type, Optional<?> value) {
    final String id = String.valueOf(Registries.DATA_COMPONENT_TYPE.getId(type));
    return id + VALUE_SEPARATOR + value.map(String::valueOf).orElse(REMOVED);
  }
}
