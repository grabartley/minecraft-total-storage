package com.grahambartley.totalstorage.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.grahambartley.totalstorage.storage.ScanRegion;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

class ClaimRulesTest {
  private static final BlockPos HERE = new BlockPos(10, 64, 10);

  static Stream<Arguments> footprints() {
    return Stream.of(
        Arguments.of(Optional.empty(), List.of(HERE)),
        Arguments.of(Optional.of(Direction.EAST), List.of(HERE, HERE.east())),
        Arguments.of(Optional.of(Direction.NORTH), List.of(HERE, HERE.north())));
  }

  @ParameterizedTest
  @MethodSource("footprints")
  void aContainerCoversItsOwnBlockAndItsDoubleChestPartner(
      Optional<Direction> partnerSide, List<BlockPos> expected) {
    assertEquals(expected, ClaimRules.footprint(HERE, partnerSide));
  }

  @ParameterizedTest
  @CsvSource({"false, false, true", "false, true, true", "true, true, true", "true, false, false"})
  void anOwnerIsOnlyWrittenOffWhenItsLoadedBlockIsNoPoweredTerminal(
      boolean chunkLoaded, boolean poweredTerminal, boolean live) {
    assertEquals(live, ClaimRules.ownerIsLive(chunkLoaded, () -> poweredTerminal));
  }

  @ParameterizedTest
  @CsvSource({
    "true, true, true, true",
    "true, false, true, true",
    "false, true, false, true",
    "false, true, true, false",
    "false, false, false, false",
    "false, false, true, false"
  })
  void aClaimIsKeptWhileItsContainerIsSeenOrOnlyUnloaded(
      boolean seenByScan, boolean inRegion, boolean chunkLoaded, boolean kept) {
    assertEquals(kept, ClaimRules.keeps(seenByScan, inRegion, chunkLoaded));
  }

  @ParameterizedTest
  @CsvSource({"2, true", "5, true", "6, false"})
  void aRegionReachesAReleaseWhenAnyReleasedContainerIsInside(int distance, boolean reached) {
    ScanRegion region = new ScanRegion(HERE, 5);

    assertEquals(reached, ClaimRules.reaches(region, List.of(HERE.up(40), HERE.east(distance))));
  }
}
