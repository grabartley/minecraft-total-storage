package com.grahambartley.totalstorage.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import java.util.Set;
import net.minecraft.entity.player.PlayerEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@ExtendWith(MinecraftBootstrap.class)
class FuzzySearchAttachmentTest {
  private static final FilterCandidate PICKAXE =
      new FilterCandidate("minecraft:diamond_pickaxe", "Diamond Pickaxe", Set.of("tools"));

  @ParameterizedTest
  @CsvSource({
    "diamond_pickaxe,EXACT",
    "diamond,PREFIX",
    "pick,SUBSTRING",
    "dpick,NONE",
    "dmndpckx,NONE"
  })
  void aSearchWithNoPlayerBehindItMatchesLiterally(String raw, MatchStrength expected) {
    final ItemFilter filter =
        ItemFilter.ofQuery(SearchQuery.parse(raw)).withFuzzy(FuzzySearchAttachment.get(null));

    assertEquals(expected, FilterEvaluator.strengthOf(PICKAXE, filter));
  }

  @Test
  void aPlayerWhoNeverChoseHasItOff() {
    PlayerEntity player = mock(PlayerEntity.class);
    when(player.getAttachedOrElse(eq(FuzzySearchAttachment.TYPE), anyBoolean()))
        .thenAnswer(call -> call.getArgument(1));

    assertFalse(FuzzySearchAttachment.get(player));
  }

  @ParameterizedTest
  @ValueSource(booleans = {true, false})
  void aChoiceIsKeptOnThePlayerWhoMadeIt(boolean choice) {
    PlayerEntity player = mock(PlayerEntity.class);

    FuzzySearchAttachment.set(player, choice);

    verify(player).setAttached(FuzzySearchAttachment.TYPE, choice);
  }
}
