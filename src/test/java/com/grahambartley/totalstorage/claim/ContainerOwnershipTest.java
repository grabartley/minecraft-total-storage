package com.grahambartley.totalstorage.claim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grahambartley.totalstorage.MinecraftBootstrap;
import com.grahambartley.totalstorage.block.TerminalBlock;
import com.grahambartley.totalstorage.storage.ContainerScanResult;
import com.grahambartley.totalstorage.storage.ScanRegion;
import com.grahambartley.totalstorage.storage.StorageOrigin;
import com.grahambartley.totalstorage.storage.StorageProvider;
import com.grahambartley.totalstorage.terminal.PlacedTerminal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.PersistentStateManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MinecraftBootstrap.class)
class ContainerOwnershipTest {
  private static final BlockPos OWNER = new BlockPos(9, 64, 3);
  private static final BlockPos SECOND = PlacedTerminal.TERMINAL;
  private static final BlockPos CONTAINER = PlacedTerminal.CONTAINER;

  private final PlacedTerminal placed = new PlacedTerminal();
  private final ServerChunkManager chunks = mock(ServerChunkManager.class);

  @BeforeEach
  void startWithNoClaims() {
    final PersistentStateManager saved = mock(PersistentStateManager.class);
    final ContainerClaimState claims = new ContainerClaimState();
    when(saved.getOrCreate(any(), any())).thenReturn(claims);
    when(placed.world().getPersistentStateManager()).thenReturn(saved);
    when(placed.world().getChunkManager()).thenReturn(chunks);
    chunksLoaded(true);
    ownerPowered(true);
  }

  @AfterEach
  void close() {
    placed.close();
  }

  @ParameterizedTest(name = "chunk loaded: {0}, terminal powered: {1}")
  @CsvSource({"true, true, true", "false, false, true", "true, false, false"})
  void aSecondTerminalOnlyTakesAContainerWhoseOwnerIsKnownToBeOff(
      boolean loaded, boolean powered, boolean kept) {
    scan(OWNER, 8, CONTAINER);
    chunksLoaded(loaded);
    ownerPowered(powered);

    assertEquals(kept ? List.of() : List.of(CONTAINER), scan(SECOND, 8, CONTAINER));
    assertOwner(kept ? OWNER : SECOND, CONTAINER);
  }

  @Test
  void aSmallerRadiusOffersTheContainersItDropsToTheOtherTerminal() {
    scan(OWNER, 8, CONTAINER);

    scan(OWNER, 1);

    assertUnowned(CONTAINER);
    verify(placed.network()).rescan();
  }

  @Test
  void aTerminalThatStopsOffersItsContainersToTheOtherTerminal() {
    scan(OWNER, 8, CONTAINER);

    ContainerOwnership.release(placed.world(), OWNER);

    assertUnowned(CONTAINER);
    verify(placed.network()).rescan();
  }

  @Test
  void aTerminalThatHeldNothingWakesNobodyWhenItStops() {
    ContainerOwnership.release(placed.world(), OWNER);

    verify(placed.network(), never()).rescan();
  }

  @Test
  void aDoubleChestIsNeverSplitBetweenTwoTerminals() {
    final BlockPos partner = CONTAINER.east();
    placeChestHalf(CONTAINER, ChestType.LEFT);
    placeChestHalf(partner, ChestType.RIGHT);

    scan(OWNER, 8, CONTAINER);

    assertOwner(OWNER, partner);
    assertEquals(List.of(), scan(SECOND, 8, partner));
  }

  @Test
  void aContainerThatIsGoneIsOwnedByNobody() {
    scan(OWNER, 8, CONTAINER);

    ContainerOwnership.containerRemoved(placed.world(), CONTAINER);

    assertUnowned(CONTAINER);
  }

  private List<BlockPos> scan(BlockPos terminal, int radius, BlockPos... found) {
    final List<StorageProvider> providers =
        Stream.of(found)
            .map(
                pos ->
                    StorageProvider.of(
                        new StorageOrigin(PlacedTerminal.OVERWORLD, pos), Storage.empty()))
            .toList();
    return ContainerOwnership.claim(
            placed.world(),
            new ScanRegion(terminal, radius),
            new ContainerScanResult(providers, 1, 0, 0L))
        .providers()
        .stream()
        .map(provider -> provider.origin().pos())
        .toList();
  }

  private void placeChestHalf(BlockPos pos, ChestType type) {
    when(placed.world().getBlockState(pos))
        .thenReturn(
            Blocks.CHEST
                .getDefaultState()
                .with(ChestBlock.FACING, Direction.NORTH)
                .with(ChestBlock.CHEST_TYPE, type));
  }

  private void chunksLoaded(boolean loaded) {
    when(chunks.isChunkLoaded(anyInt(), anyInt())).thenReturn(loaded);
  }

  private void ownerPowered(boolean powered) {
    final BlockState state = mock(BlockState.class);
    final TerminalBlock block = mock(TerminalBlock.class);
    when(state.getBlock()).thenReturn(block);
    when(state.get(TerminalBlock.POWERED)).thenReturn(powered);
    when(placed.world().getBlockState(OWNER)).thenReturn(state);
  }

  private void assertOwner(BlockPos terminal, BlockPos container) {
    assertEquals(Optional.of(terminal), ContainerOwnership.ownerOf(placed.world(), container));
  }

  private void assertUnowned(BlockPos container) {
    assertEquals(Optional.empty(), ContainerOwnership.ownerOf(placed.world(), container));
  }
}
