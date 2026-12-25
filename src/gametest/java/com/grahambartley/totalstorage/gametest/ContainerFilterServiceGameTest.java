package com.grahambartley.totalstorage.gametest;

import com.grahambartley.totalstorage.access.TerminalCaller;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.terminal.ContainerFilterService;
import com.grahambartley.totalstorage.terminal.ContainerRoleEntry;
import com.grahambartley.totalstorage.terminal.ContainerRoleService;
import com.grahambartley.totalstorage.terminal.RoleChangeOutcome;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;

public final class ContainerFilterServiceGameTest implements FabricGameTest {
  private static final String BATCH = "container-filters";
  private static final int TICK_LIMIT = 60;

  private final ContainerFilterService filters = new ContainerFilterService();
  private final ContainerRoleService roles = new ContainerRoleService();

  @GameTest(
      templateName = NetworkOperationFixture.CONTAINER_PAD,
      batchId = BATCH,
      tickLimit = TICK_LIMIT)
  public void theOwnerCanSayWhatAFilteredContainerAccepts(TestContext context) {
    ServerPlayerEntity owner = filteredEast(context);

    RoleChangeOutcome outcome =
        filters.accept(
            context.getWorld(),
            terminal(context),
            TerminalCaller.of(owner),
            east(context),
            "ores_and_minerals",
            true);

    context.assertTrue(outcome == RoleChangeOutcome.CHANGED, "The tag should have been written");
    context.assertTrue(
        filters
            .filterOf(context.getWorld(), terminal(context), east(context))
            .hasTag("ores_and_minerals"),
        "The container should now accept that tag");
    context.assertTrue(
        rowFor(context).accepts("ores_and_minerals"),
        "The row should carry it, got " + rowFor(context).acceptedTags());
    NetworkOperationFixture.finish(context, owner);
  }

  private ServerPlayerEntity filteredEast(TestContext context) {
    NetworkOperationFixture.placeBarrel(context, NetworkOperationFixture.EAST_BARREL);
    final ServerPlayerEntity owner = NetworkOperationFixture.openTerminal(context);
    roles.assign(
        context.getWorld(),
        terminal(context),
        TerminalCaller.of(owner),
        east(context),
        ContainerRole.FILTERED);
    return owner;
  }

  private ContainerRoleEntry rowFor(TestContext context) {
    final List<ContainerRoleEntry> rows = roles.containers(context.getWorld(), terminal(context));
    return rows.stream()
        .filter(row -> row.container().equals(east(context)))
        .findFirst()
        .orElseThrow();
  }

  private static BlockPos terminal(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.TERMINAL);
  }

  private static BlockPos east(TestContext context) {
    return context.getAbsolutePos(NetworkOperationFixture.EAST_BARREL);
  }
}
