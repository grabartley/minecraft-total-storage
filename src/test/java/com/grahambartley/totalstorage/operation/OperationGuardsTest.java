package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class OperationGuardsTest {
  private static final UUID PLAYER = UUID.nameUUIDFromBytes("player".getBytes());
  private static final UUID SOMEBODY_ELSE = UUID.nameUUIDFromBytes("other".getBytes());
  private static final int COOLDOWN = 10;

  @Test
  void theFirstAskAlwaysSucceeds() {
    assertTrue(new OperationGuards().claim(PLAYER, ExpensiveOperation.RESCAN, 0L, COOLDOWN));
  }

  @Test
  void askingAgainWithinTheCooldownIsRefused() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);

    assertFalse(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 109L, COOLDOWN));
  }

  @Test
  void theTickTheCooldownExpiresOnIsAllowed() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 110L, COOLDOWN));
  }

  @Test
  void beingRefusedDoesNotPushTheCooldownFurtherOut() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);
    for (long tick = 101L; tick < 110L; tick++) {
      cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, tick, COOLDOWN);
    }

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 110L, COOLDOWN));
  }

  @Test
  void onePlayersCooldownDoesNotBindAnother() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);

    assertTrue(cooldowns.claim(SOMEBODY_ELSE, ExpensiveOperation.RESCAN, 100L, COOLDOWN));
  }

  @Test
  void oneOperationsCooldownDoesNotBindAnother() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.DEPOSIT_ALL, 100L, COOLDOWN);

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN));
  }

  @ParameterizedTest
  @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
  void aCooldownOfNothingNeverRefuses(int cooldown) {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 5L, cooldown);

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 5L, cooldown));
    assertEquals(0L, cooldowns.remaining(PLAYER, ExpensiveOperation.RESCAN, 5L, cooldown));
  }

  @Test
  void whatIsLeftToWaitCountsDown() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);

    assertEquals(10L, cooldowns.remaining(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN));
    assertEquals(1L, cooldowns.remaining(PLAYER, ExpensiveOperation.RESCAN, 109L, COOLDOWN));
    assertEquals(0L, cooldowns.remaining(PLAYER, ExpensiveOperation.RESCAN, 110L, COOLDOWN));
  }

  @Test
  void aPlayerWhoHasNeverAskedHasNothingToWaitFor() {
    assertEquals(
        0L, new OperationGuards().remaining(PLAYER, ExpensiveOperation.RESCAN, 50L, COOLDOWN));
  }

  @Test
  void aClockThatWentBackwardsDoesNotStrandAPlayerOnCooldown() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 1000L, COOLDOWN);

    assertEquals(0L, cooldowns.remaining(PLAYER, ExpensiveOperation.RESCAN, 5L, COOLDOWN));
    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 5L, COOLDOWN));
  }

  @Test
  void forgettingAPlayerLetsThemActAgainAtOnce() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 100L, COOLDOWN);

    cooldowns.forget(PLAYER);

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 101L, COOLDOWN));
  }

  @Test
  void clearingDropsEveryPlayer() {
    OperationGuards cooldowns = new OperationGuards();
    cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 1L, COOLDOWN);
    cooldowns.claim(SOMEBODY_ELSE, ExpensiveOperation.DEPOSIT_ALL, 1L, COOLDOWN);

    cooldowns.clear();

    assertTrue(cooldowns.claim(PLAYER, ExpensiveOperation.RESCAN, 2L, COOLDOWN));
    assertTrue(cooldowns.claim(SOMEBODY_ELSE, ExpensiveOperation.DEPOSIT_ALL, 2L, COOLDOWN));
  }

  @ParameterizedTest
  @EnumSource(ExpensiveOperation.class)
  void everyOperationIsRateLimitedIndependently(ExpensiveOperation operation) {
    OperationGuards cooldowns = new OperationGuards();

    assertTrue(cooldowns.claim(PLAYER, operation, 0L, COOLDOWN));
    assertFalse(cooldowns.claim(PLAYER, operation, 1L, COOLDOWN));
  }

  @Test
  void aCooldownWithoutAPlayerOrAnOperationIsARefusalToGuess() {
    OperationGuards cooldowns = new OperationGuards();

    assertThrows(
        NullPointerException.class,
        () -> cooldowns.claim(null, ExpensiveOperation.RESCAN, 0L, COOLDOWN));
    assertThrows(NullPointerException.class, () -> cooldowns.claim(PLAYER, null, 0L, COOLDOWN));
  }
}
