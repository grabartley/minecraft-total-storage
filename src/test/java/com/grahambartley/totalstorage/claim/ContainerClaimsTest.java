package com.grahambartley.totalstorage.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerClaimsTest {
  private static final BlockPos FIRST = new BlockPos(0, 64, 0);
  private static final BlockPos SECOND = new BlockPos(8, 64, 0);
  private static final BlockPos BARREL = new BlockPos(4, 64, 0);
  private static final BlockPos LEFT_HALF = new BlockPos(4, 64, 2);
  private static final BlockPos RIGHT_HALF = new BlockPos(5, 64, 2);

  private final AtomicInteger changes = new AtomicInteger();
  private final ContainerClaims claims = new ContainerClaims(changes::incrementAndGet);

  private boolean claim(BlockPos terminal, BlockPos... footprint) {
    return claims.claim(terminal, List.of(footprint), owner -> true);
  }

  @Test
  void aFreeContainerGoesToTheFirstTerminalThatClaimsIt() {
    assertTrue(claim(FIRST, BARREL));

    assertEquals(Optional.of(FIRST), claims.ownerOf(BARREL));
    assertEquals(1, changes.get());
  }

  @Test
  void aClaimedContainerIsRefusedToASecondTerminal() {
    claim(FIRST, BARREL);

    assertFalse(claim(SECOND, BARREL));

    assertEquals(Optional.of(FIRST), claims.ownerOf(BARREL));
    assertEquals(1, changes.get());
  }

  @Test
  void claimingAgainAsTheOwnerChangesNothing() {
    claim(FIRST, BARREL);

    assertTrue(claim(FIRST, BARREL));

    assertEquals(1, changes.get());
  }

  @Test
  void aClaimWhoseOwnerIsGoneIsTakenOver() {
    claim(FIRST, BARREL);

    assertTrue(claims.claim(SECOND, List.of(BARREL), owner -> false));

    assertEquals(Optional.of(SECOND), claims.ownerOf(BARREL));
  }

  @ParameterizedTest
  @CsvSource({"true, false", "false, true", "true, true"})
  void aDoubleChestWithEitherHalfClaimedElsewhereIsRefusedWhole(
      boolean leftTaken, boolean rightTaken) {
    if (leftTaken) {
      claim(FIRST, LEFT_HALF);
    }
    if (rightTaken) {
      claim(FIRST, RIGHT_HALF);
    }

    assertFalse(claim(SECOND, LEFT_HALF, RIGHT_HALF));

    assertEquals(leftTaken ? Optional.of(FIRST) : Optional.empty(), claims.ownerOf(LEFT_HALF));
    assertEquals(rightTaken ? Optional.of(FIRST) : Optional.empty(), claims.ownerOf(RIGHT_HALF));
  }

  @Test
  void bothHalvesOfADoubleChestAreClaimedTogether() {
    assertTrue(claim(FIRST, LEFT_HALF, RIGHT_HALF));

    assertEquals(Optional.of(FIRST), claims.ownerOf(LEFT_HALF));
    assertEquals(Optional.of(FIRST), claims.ownerOf(RIGHT_HALF));
  }

  static Stream<Arguments> releases() {
    return Stream.of(
        Arguments.of(
            Named.<BiConsumer<ContainerClaims, BlockPos>>of(
                "the terminal is broken or loses power", ContainerClaims::release)),
        Arguments.of(
            Named.<BiConsumer<ContainerClaims, BlockPos>>of(
                "the radius no longer covers it",
                (claims, terminal) -> claims.releaseUnless(terminal, container -> false))),
        Arguments.of(
            Named.<BiConsumer<ContainerClaims, BlockPos>>of(
                "the container is removed",
                (claims, terminal) -> claims.releaseContainer(BARREL))));
  }

  @ParameterizedTest
  @MethodSource("releases")
  void aReleasedContainerIsFreeForTheNextTerminal(BiConsumer<ContainerClaims, BlockPos> release) {
    claim(FIRST, BARREL);

    release.accept(claims, FIRST);

    assertEquals(Optional.empty(), claims.ownerOf(BARREL));
    assertTrue(claim(SECOND, BARREL));
    assertEquals(3, changes.get());
  }

  @Test
  void releasingATerminalLeavesOtherTerminalsClaimsAlone() {
    claim(FIRST, BARREL);
    claim(SECOND, LEFT_HALF, RIGHT_HALF);

    assertEquals(List.of(BARREL), claims.release(FIRST));

    assertEquals(Optional.of(SECOND), claims.ownerOf(LEFT_HALF));
    assertEquals(2, claims.size());
  }

  @Test
  void onlyTheClaimsThatAreNotKeptAreReleased() {
    claim(FIRST, BARREL);
    claim(FIRST, LEFT_HALF, RIGHT_HALF);

    List<BlockPos> released = claims.releaseUnless(FIRST, BARREL::equals);

    assertEquals(Set.of(LEFT_HALF, RIGHT_HALF), new HashSet<>(released));
    assertEquals(Optional.of(FIRST), claims.ownerOf(BARREL));
  }

  @Test
  void releasingNothingReportsNoChange() {
    claim(FIRST, BARREL);

    assertEquals(List.of(), claims.release(SECOND));
    assertFalse(claims.releaseContainer(LEFT_HALF));

    assertEquals(1, changes.get());
  }

  @ParameterizedTest
  @CsvSource({"true", "false"})
  void aReloadKeepsTheOwnerWhicheverTerminalAsksFirst(boolean ownerAsksFirst) {
    claim(FIRST, BARREL);
    ContainerClaims reloaded = ContainerClaims.fromLongs(claims.toLongs(), () -> {});

    if (ownerAsksFirst) {
      assertTrue(reloaded.claim(FIRST, List.of(BARREL), owner -> true));
    }
    assertFalse(reloaded.claim(SECOND, List.of(BARREL), owner -> true));

    assertEquals(Optional.of(FIRST), reloaded.ownerOf(BARREL));
  }
}
