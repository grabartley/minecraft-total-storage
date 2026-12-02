package com.grahambartley.totalstorage.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ContainerClaimStateTest {
  private static final BlockPos TERMINAL = new BlockPos(-3, 70, 12);

  @ParameterizedTest
  @ValueSource(ints = {0, 1, 2, 40})
  void savedClaimsComeBackWithTheSameOwners(int containers) {
    ContainerClaimState saved = new ContainerClaimState();
    for (int index = 0; index < containers; index++) {
      saved.claims().claim(TERMINAL, List.of(new BlockPos(index, -60, -index)), owner -> true);
    }

    ContainerClaimState loaded =
        ContainerClaimState.fromNbt(saved.writeNbt(new NbtCompound(), null), null);

    assertEquals(containers, loaded.claims().size());
    for (int index = 0; index < containers; index++) {
      assertEquals(
          Optional.of(TERMINAL), loaded.claims().ownerOf(new BlockPos(index, -60, -index)));
    }
  }

  @Test
  void aWorldSavedBeforeClaimsExistedLoadsWithNone() {
    assertEquals(0, ContainerClaimState.fromNbt(new NbtCompound(), null).claims().size());
  }

  @Test
  void aChangedClaimMarksTheStateForSaving() {
    ContainerClaimState state = new ContainerClaimState();
    assertFalse(state.isDirty());

    state.claims().claim(TERMINAL, List.of(BlockPos.ORIGIN), owner -> true);

    assertTrue(state.isDirty());
  }
}
