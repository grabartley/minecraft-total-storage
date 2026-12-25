package com.grahambartley.totalstorage.terminal;

import com.grahambartley.totalstorage.access.TerminalAccessRules;
import com.grahambartley.totalstorage.access.TerminalAccessService;
import com.grahambartley.totalstorage.filter.FilterCandidate;
import com.grahambartley.totalstorage.filter.FilterText;
import com.grahambartley.totalstorage.filter.ItemFilter;
import com.grahambartley.totalstorage.filter.NetworkFilterCandidates;
import com.grahambartley.totalstorage.network.PayloadCapLog;
import com.grahambartley.totalstorage.tag.NetworkTag;
import com.grahambartley.totalstorage.tag.NetworkTagSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class NetworkTagViewService {

  public NetworkTagView viewFor(
      ServerPlayerEntity player, BlockPos terminal, Optional<ItemVariant> subject) {
    return viewFor(player, terminal, subject, ItemFilter.NONE);
  }

  public NetworkTagView viewFor(
      ServerPlayerEntity player,
      BlockPos terminal,
      Optional<ItemVariant> subject,
      ItemFilter narrowing) {
    if (player == null || terminal == null || !(player.getWorld() instanceof ServerWorld world)) {
      return NetworkTagView.pending();
    }
    final TerminalSettings settings = TerminalLookup.settingsAt(world, terminal).orElse(null);
    if (settings == null) {
      return NetworkTagView.pending();
    }
    final NetworkTagSet tags = settings.tags();
    final Map<String, Integer> carried =
        countByTag(NetworkTagCandidates.of(world, terminal, tags, narrowing));
    return new NetworkTagView(
        TerminalAccessRules.mayAdminister(
            settings, player.getUuid(), TerminalAccessService.isOperator(player)),
        entriesOf(tags, carried),
        subject == null ? Optional.empty() : subject,
        subjectTags(tags, subject));
  }

  private static List<NetworkTagEntry> entriesOf(NetworkTagSet tags, Map<String, Integer> carried) {
    final List<NetworkTagEntry> entries = new ArrayList<>(tags.all().size());
    for (final NetworkTag tag : tags.all()) {
      if (entries.size() >= NetworkTagView.MAX_TAGS) {
        PayloadCapLog.reached("network tags", NetworkTagView.MAX_TAGS, tags.all().size());
        break;
      }
      entries.add(
          new NetworkTagEntry(
              tag.id(),
              tag.displayName(),
              tag.immutable(),
              tag.items().size(),
              carried.getOrDefault(FilterText.tagId(tag.id()), 0)));
    }
    return List.copyOf(entries);
  }

  private static Set<String> subjectTags(NetworkTagSet tags, Optional<ItemVariant> subject) {
    if (subject == null || subject.isEmpty()) {
      return Set.of();
    }
    return new LinkedHashSet<>(new NetworkFilterCandidates(tags).of(subject.get()).tags());
  }

  private static Map<String, Integer> countByTag(Iterable<FilterCandidate> candidates) {
    final Map<String, Integer> carried = new HashMap<>();
    for (final FilterCandidate candidate : candidates) {
      for (final String tag : candidate.tags()) {
        carried.merge(tag, 1, Integer::sum);
      }
    }
    return carried;
  }
}
