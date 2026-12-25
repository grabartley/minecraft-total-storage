package com.grahambartley.totalstorage.terminal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class TerminalNetworkRegistryTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));

  private static final RegistryKey<World> NETHER =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "the_nether"));
  private static final TerminalAddress FIRST =
      new TerminalAddress(OVERWORLD, new BlockPos(0, 64, 0));
  private static final TerminalAddress SECOND =
      new TerminalAddress(OVERWORLD, new BlockPos(9, 64, 9));

  private static final StorageOrigin SHARED = originAt(OVERWORLD, 0);
  private static final StorageOrigin FIRST_ONLY = originAt(OVERWORLD, 1);
  private static final StorageOrigin SECOND_ONLY = originAt(OVERWORLD, 2);
  private static final StorageOrigin UNRELATED = originAt(OVERWORLD, 9);

  private final TerminalNetworkRegistry<String> registry = new TerminalNetworkRegistry<>();
  private final TerminalNetworkRegistry<List<StorageOrigin>> networks =
      new TerminalNetworkRegistry<>();

  @Test
  void aRegistryStartsWithNothingRunning() {
    assertEquals(List.of(), registry.addresses());
    assertFalse(registry.isActive(FIRST));
    assertEquals(Optional.empty(), registry.find(FIRST));
  }

  @Test
  void anActivatedTerminalIsFoundByItsAddress() {
    assertEquals(Optional.empty(), registry.activate(FIRST, "network"));

    assertTrue(registry.isActive(FIRST));
    assertEquals(Optional.of("network"), registry.find(FIRST));
    assertEquals(List.of(FIRST), registry.addresses());
  }

  @Test
  void terminalsAreTrackedIndependently() {
    registry.activate(FIRST, "first");
    registry.activate(SECOND, "second");
    assertEquals(List.of(FIRST, SECOND), registry.addresses());

    registry.deactivate(FIRST);

    assertFalse(registry.isActive(FIRST));
    assertEquals(Optional.of("second"), registry.find(SECOND));
  }

  @Test
  void activatingAnAddressTwiceHandsBackWhatItReplaced() {
    registry.activate(FIRST, "first");

    Optional<String> replaced = registry.activate(FIRST, "second");

    assertEquals(Optional.of("first"), replaced);
    assertEquals(Optional.of("second"), registry.find(FIRST));
    assertEquals(List.of(FIRST), registry.addresses());
  }

  @Test
  void deactivatingHandsBackTheNetworkOnceSoItCanBeToldToStop() {
    registry.activate(FIRST, "network");

    assertEquals(Optional.of("network"), registry.deactivate(FIRST));
    assertEquals(Optional.empty(), registry.deactivate(FIRST));
    assertFalse(registry.isActive(FIRST));
    assertEquals(List.of(), registry.addresses());
  }

  @Test
  void clearEmptiesTheRegistryAndHandsBackEveryNetwork() {
    registry.activate(FIRST, "first");
    registry.activate(SECOND, "second");

    List<String> cleared = registry.clear();

    assertEquals(List.of("first", "second"), cleared);
    assertEquals(List.of(), registry.addresses());
    assertEquals(List.of(), registry.clear());
  }

  @Test
  void aNullAddressIsUnknownRatherThanAFailure() {
    registry.activate(FIRST, "network");

    assertFalse(registry.isActive(null));
    assertEquals(Optional.empty(), registry.find(null));
    assertEquals(Optional.empty(), registry.deactivate(null));
    assertEquals(List.of(FIRST), registry.addresses());
  }

  @Test
  void anActivationNeedsBothAnAddressAndANetwork() {
    assertThrows(NullPointerException.class, () -> registry.activate(null, "network"));
    assertThrows(NullPointerException.class, () -> registry.activate(FIRST, null));
  }

  @Test
  void aNetworkThatNamesNoContainersIsSkippedRatherThanThrowing() {
    final TerminalNetworkRegistry<String> silent = new TerminalNetworkRegistry<>();
    silent.activate(FIRST, "a network still starting up");

    assertEquals(List.of(), silent.holdingAny(List.of(SHARED), network -> null));
  }

  @Test
  void findingHoldersNeedsAWayToReadANetwork() {
    assertThrows(NullPointerException.class, () -> networks.holdingAny(List.of(SHARED), null));
  }

  private static StorageOrigin originAt(RegistryKey<World> worldKey, int x) {
    return new StorageOrigin(worldKey, new BlockPos(x, 64, 0));
  }

  static Stream<Arguments> changes() {
    final List<StorageOrigin> first = List.of(SHARED, FIRST_ONLY);
    final List<StorageOrigin> second = List.of(SHARED, SECOND_ONLY);
    return Stream.of(
        Arguments.of(
            "a container both hold", first, second, List.of(SHARED), List.of(FIRST, SECOND)),
        Arguments.of(
            "a container only one holds", first, second, List.of(SECOND_ONLY), List.of(SECOND)),
        Arguments.of("two containers of one terminal", first, List.of(), first, List.of(FIRST)),
        Arguments.of("a container nobody holds", first, second, List.of(UNRELATED), List.of()),
        Arguments.of(
            "the same position in another world",
            first,
            second,
            List.of(originAt(NETHER, 0)),
            List.of()),
        Arguments.of("no containers", first, second, List.of(), List.of()),
        Arguments.of("nothing at all", first, second, null, List.of()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("changes")
  void aChangeNamesOnceEachTerminalHoldingWhatChanged(
      String label,
      List<StorageOrigin> first,
      List<StorageOrigin> second,
      List<StorageOrigin> changed,
      List<TerminalAddress> expected) {
    networks.activate(FIRST, first);
    networks.activate(SECOND, second);

    assertEquals(expected, networks.holdingAny(changed, network -> network));
  }
}
