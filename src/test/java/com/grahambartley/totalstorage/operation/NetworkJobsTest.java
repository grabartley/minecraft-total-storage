package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.grahambartley.shared.config.api.WorldSettings;
import com.grahambartley.totalstorage.config.TotalStorageConfig;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import java.util.UUID;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class NetworkJobsTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.ofVanilla("overworld"));

  private static final TerminalAddress TERMINAL =
      new TerminalAddress(OVERWORLD, new BlockPos(1, 2, 3));
  private static final TerminalAddress ANOTHER_TERMINAL =
      new TerminalAddress(OVERWORLD, new BlockPos(4, 2, 3));

  private static class RecordingJob implements NetworkJob {
    private boolean cancelled;

    @Override
    public ExpensiveOperation operation() {
      return ExpensiveOperation.SORT_NETWORK;
    }

    @Override
    public UUID actor() {
      return UUID.nameUUIDFromBytes("actor".getBytes());
    }

    @Override
    public boolean hasNothingToDo() {
      return false;
    }

    @Override
    public NetworkJobState advance(int budget) {
      return NetworkJobState.RUNNING;
    }

    @Override
    public OperationReport report() {
      return OperationReport.nothing();
    }

    @Override
    public void cancel() {
      cancelled = true;
    }
  }

  @Test
  void aNetworkWithNoJobIsNotRunningOne() {
    assertFalse(new NetworkJobs().isRunning(TERMINAL));
  }

  @Test
  void startingAJobPutsTheNetworkToWork() {
    NetworkJobs jobs = new NetworkJobs();

    assertTrue(jobs.start(TERMINAL, new RecordingJob(), 0));
    assertTrue(jobs.isRunning(TERMINAL));
  }

  @Test
  void oneNetworkRunsOneJobAtATime() {
    NetworkJobs jobs = new NetworkJobs();
    jobs.start(TERMINAL, new RecordingJob(), 0);

    assertFalse(jobs.start(TERMINAL, new RecordingJob(), 0));
  }

  @Test
  void twoNetworksRunTheirOwnJobs() {
    NetworkJobs jobs = new NetworkJobs();

    jobs.start(TERMINAL, new RecordingJob(), 0);
    jobs.start(ANOTHER_TERMINAL, new RecordingJob(), 0);

    assertTrue(jobs.isRunning(TERMINAL));
    assertTrue(jobs.isRunning(ANOTHER_TERMINAL));
  }

  @Test
  void cancellingStopsTheJobAndForgetsIt() {
    NetworkJobs jobs = new NetworkJobs();
    RecordingJob job = new RecordingJob();
    jobs.start(TERMINAL, job, 0);

    assertTrue(jobs.cancel(null, TERMINAL, null));
    assertTrue(job.cancelled);
    assertFalse(jobs.isRunning(TERMINAL));
  }

  @Test
  void cancellingANetworkWithNoJobChangesNothing() {
    assertFalse(new NetworkJobs().cancel(null, TERMINAL, null));
  }

  @Test
  void cancellingNothingAtAllIsHarmless() {
    assertFalse(new NetworkJobs().cancel(null, null, null));
  }

  @Test
  void aNetworkWithNoAddressIsNeverRunning() {
    assertFalse(new NetworkJobs().isRunning(null));
  }

  @Test
  void clearingStopsEveryJob() {
    NetworkJobs jobs = new NetworkJobs();
    RecordingJob job = new RecordingJob();
    jobs.start(TERMINAL, job, 0);

    jobs.clear();

    assertTrue(job.cancelled);
    assertFalse(jobs.isRunning(TERMINAL));
  }

  @Test
  void aJobNeedsANetworkToRunOn() {
    NetworkJobs jobs = new NetworkJobs();

    assertThrows(NullPointerException.class, () -> jobs.start(null, new RecordingJob(), 0));
    assertThrows(NullPointerException.class, () -> jobs.start(TERMINAL, null, 0));
  }

  @Test
  void tickingWithoutAServerLeavesEveryJobWhereItWas() {
    NetworkJobs jobs = new NetworkJobs();
    jobs.start(TERMINAL, new RecordingJob(), 0);

    jobs.tick(null);

    assertTrue(jobs.isRunning(TERMINAL));
  }

  @Test
  void aStepThatThrowsDropsItsOwnJobAndLeavesTheOthersRunning() {
    MinecraftServer server = mock(MinecraftServer.class);
    when(server.getPlayerManager()).thenReturn(mock(PlayerManager.class));
    NetworkJobs jobs = new NetworkJobs();
    RecordingJob failing =
        new RecordingJob() {
          @Override
          public NetworkJobState advance(int budget) {
            throw new IllegalStateException("a step that could not settle");
          }
        };
    RecordingJob healthy = new RecordingJob();
    jobs.start(TERMINAL, failing, 0);
    jobs.start(ANOTHER_TERMINAL, healthy, 0);
    try (MockedStatic<WorldSettings> settings = mockStatic(WorldSettings.class);
        MockedStatic<NetworkOperationStatus> status = mockStatic(NetworkOperationStatus.class)) {
      settings
          .when(() -> WorldSettings.value(TotalStorageConfig.MOVES_PER_TICK_BUDGET))
          .thenReturn(1);
      jobs.tick(server);
      status.verify(
          () -> NetworkOperationStatus.idle(server, TERMINAL, ExpensiveOperation.SORT_NETWORK));
    }
    assertFalse(jobs.isRunning(TERMINAL));
    assertTrue(failing.cancelled);
    assertTrue(jobs.isRunning(ANOTHER_TERMINAL));
    assertFalse(healthy.cancelled);
  }
}
