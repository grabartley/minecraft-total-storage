package com.grahambartley.totalstorage.operation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.block.entity.TerminalBlockEntity;
import com.grahambartley.totalstorage.filter.FilterCandidate;
import com.grahambartley.totalstorage.lifecycle.NetworkMembership;
import com.grahambartley.totalstorage.storage.ContainerAssignment;
import com.grahambartley.totalstorage.storage.ContainerAssignments;
import com.grahambartley.totalstorage.storage.ContainerDiscoveryScan;
import com.grahambartley.totalstorage.storage.ContainerFilter;
import com.grahambartley.totalstorage.storage.ContainerRole;
import com.grahambartley.totalstorage.storage.ContainerScanResult;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.terminal.TerminalAddress;
import com.grahambartley.totalstorage.terminal.TerminalNetworks;
import com.grahambartley.totalstorage.terminal.TerminalSettings;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@ExtendWith(MinecraftBootstrap.class)
class QuickStackTargetsTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final BlockPos PLAYER = new BlockPos(0, 64, 0);
  private static final BlockPos CHEST = new BlockPos(2, 64, 0);
  private static final BlockPos BARREL = new BlockPos(3, 64, 0);
  private static final BlockPos FIRST_TERMINAL = new BlockPos(5, 64, 0);
  private static final BlockPos SECOND_TERMINAL = new BlockPos(9, 64, 0);
  private static final int RADIUS = 8;

  private static final FilterCandidate COBBLESTONE = item("minecraft:cobblestone");
  private static final FilterCandidate DIAMOND = item("minecraft:diamond");

  private static final ContainerAssignment GENERAL =
      ContainerAssignment.of(ContainerRole.GENERAL).withName("Bulk");
  private static final ContainerAssignment COBBLESTONE_ONLY =
      ContainerAssignment.filtered(ContainerFilter.ofItems("minecraft:cobblestone"));
  private static final ContainerAssignment EXCLUDED =
      ContainerAssignment.of(ContainerRole.EXCLUDED);

  private final ServerWorld world = mock(ServerWorld.class);
  private final ServerChunkManager chunks = mock(ServerChunkManager.class);
  private final ContainerDiscoveryScan scan = mock(ContainerDiscoveryScan.class);
  private final QuickStackTargets targets = new QuickStackTargets(scan);

  @BeforeEach
  void setUp() {
    when(world.getRegistryKey()).thenReturn(OVERWORLD);
    when(world.getChunkManager()).thenReturn(chunks);
    when(chunks.isChunkLoaded(anyInt(), anyInt())).thenReturn(true);
  }

  @AfterEach
  void stopEveryNetwork() {
    TerminalNetworks.registry().clear();
  }

  @Test
  void nothingNearbyGivesNoTargets() {
    nearby();

    assertEquals(List.of(), around());
  }

  @Test
  void aContainerNoTerminalHoldsTakesAnything() {
    nearby(CHEST);

    final QuickStackTarget target = around().get(0);

    assertEquals(originAt(CHEST), target.origin());
    assertTrue(target.accepts(COBBLESTONE));
    assertTrue(target.accepts(DIAMOND));
  }

  @Test
  void anExcludedContainerIsLeftOutWhileItsNeighbourStays() {
    nearby(CHEST, BARREL);
    terminal(FIRST_TERMINAL, CHEST, EXCLUDED);

    assertEquals(List.of(originAt(BARREL)), originsOf(around()));
  }

  @Test
  void aFilteredContainerKeepsItsFilter() {
    nearby(CHEST);
    terminal(FIRST_TERMINAL, CHEST, COBBLESTONE_ONLY);

    final QuickStackTarget target = around().get(0);

    assertTrue(target.accepts(COBBLESTONE));
    assertFalse(target.accepts(DIAMOND));
  }

  static Stream<Arguments> sharedContainers() {
    return Stream.of(
        Arguments.of("general and excluded", GENERAL, EXCLUDED, List.of()),
        Arguments.of("excluded and general", EXCLUDED, GENERAL, List.of()),
        Arguments.of("filtered and excluded", COBBLESTONE_ONLY, EXCLUDED, List.of()),
        Arguments.of("excluded and filtered", EXCLUDED, COBBLESTONE_ONLY, List.of()),
        Arguments.of("general and filtered", GENERAL, COBBLESTONE_ONLY, List.of(false)),
        Arguments.of("filtered and general", COBBLESTONE_ONLY, GENERAL, List.of(false)),
        Arguments.of("general twice", GENERAL, GENERAL, List.of(true)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("sharedContainers")
  void theStrictestOfTwoTerminalsDecidesWhatMayBeStacked(
      String label, ContainerAssignment mine, ContainerAssignment theirs, List<Boolean> diamonds) {
    nearby(CHEST);
    terminal(FIRST_TERMINAL, CHEST, mine);
    terminal(SECOND_TERMINAL, CHEST, theirs);

    assertEquals(diamonds, around().stream().map(target -> target.accepts(DIAMOND)).toList());
  }

  @Test
  void aTerminalInAnUnloadedChunkHasNoSay() {
    nearby(CHEST);
    terminal(FIRST_TERMINAL, CHEST, EXCLUDED);
    when(chunks.isChunkLoaded(anyInt(), anyInt())).thenReturn(false);

    assertEquals(List.of(originAt(CHEST)), originsOf(around()));
  }

  private List<QuickStackTarget> around() {
    return targets.around(world, PLAYER, RADIUS);
  }

  private void nearby(BlockPos... containers) {
    final List<StorageProvider> providers =
        Stream.of(containers).map(QuickStackTargetsTest::providerAt).toList();
    when(scan.scan(any(), any())).thenReturn(new ContainerScanResult(providers, 1, 0, 0L));
  }

  private void terminal(BlockPos where, BlockPos container, ContainerAssignment assignment) {
    final TerminalBlockEntity block = mock(TerminalBlockEntity.class);
    when(block.settings())
        .thenReturn(
            TerminalSettings.defaults()
                .withContainers(ContainerAssignments.empty().with(container, assignment)));
    when(world.getBlockEntity(where)).thenReturn(block);
    final NetworkMembership network = mock(NetworkMembership.class);
    when(network.containers()).thenReturn(List.of(originAt(container)));
    TerminalNetworks.registry().activate(new TerminalAddress(OVERWORLD, where), network);
  }

  @SuppressWarnings("unchecked")
  private static StorageProvider providerAt(BlockPos where) {
    final Storage<ItemVariant> storage = mock(Storage.class);
    when(storage.nonEmptyViews()).thenReturn(List.of());
    return StorageProvider.of(originAt(where), storage);
  }

  private static List<StorageOrigin> originsOf(List<QuickStackTarget> found) {
    return found.stream().map(QuickStackTarget::origin).toList();
  }

  private static StorageOrigin originAt(BlockPos where) {
    return new StorageOrigin(OVERWORLD, where);
  }

  private static FilterCandidate item(String id) {
    return new FilterCandidate(id, id, Set.of());
  }
}
