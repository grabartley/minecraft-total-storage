package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NetworkJobStateTest {
  @Test
  void onlyARunningJobReportsItselfRunning() {
    assertTrue(NetworkJobState.RUNNING.isRunning());
    assertFalse(NetworkJobState.DONE.isRunning());
  }
}
