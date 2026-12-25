package com.grahambartley.totalstorage.lifecycle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ContainerLifecycleRegistryTest {
  private static final RegistryKey<World> OVERWORLD =
      RegistryKey.of(RegistryKeys.WORLD, Identifier.of("minecraft", "overworld"));
  private static final BlockPos POS = new BlockPos(8, 64, 8);
  private static final ChunkPos CHUNK = new ChunkPos(0, 0);

  private final ContainerLifecycleRegistry registry = new ContainerLifecycleRegistry();
  private final NetworkMembership network = mock(NetworkMembership.class);
  private final NetworkMembership other = mock(NetworkMembership.class);

  static Stream<Arguments> events() {
    return Stream.of(
        event(
            "a removal",
            registry -> registry.containerRemoved(OVERWORLD, POS),
            told -> told.containerRemoved(new StorageOrigin(OVERWORLD, POS))),
        event(
            "a chunk unload",
            registry -> registry.chunkUnloaded(OVERWORLD, CHUNK),
            told -> told.chunkUnloaded(OVERWORLD, CHUNK)),
        event(
            "a chunk load",
            registry -> registry.chunkLoaded(OVERWORLD, CHUNK),
            told -> told.chunkLoaded(OVERWORLD, CHUNK)),
        event(
            "a placement",
            registry -> registry.containerPlaced(OVERWORLD, CHUNK),
            told -> told.containerPlaced(OVERWORLD, CHUNK)));
  }

  private static Arguments event(
      String name,
      Consumer<ContainerLifecycleRegistry> published,
      Consumer<NetworkMembership> delivered) {
    return Arguments.of(name, published, delivered);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("events")
  void anEventReachesEverySubscriberOnce(
      String name,
      Consumer<ContainerLifecycleRegistry> published,
      Consumer<NetworkMembership> delivered) {
    registry.subscribe(network);
    registry.subscribe(network);
    registry.subscribe(other);

    published.accept(registry);

    delivered.accept(verify(network));
    delivered.accept(verify(other));
    verifyNoMoreInteractions(network, other);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("events")
  void anEventReachesNobodyWhoHasLeft(
      String name,
      Consumer<ContainerLifecycleRegistry> published,
      Consumer<NetworkMembership> delivered) {
    registry.subscribe(network);
    registry.unsubscribe(network);

    published.accept(registry);

    verifyNoInteractions(network);
  }

  @Test
  void aNetworkIsSubscribedUntilItLeavesOrTheRegistryIsCleared() {
    assertTrue(registry.isIdle());
    registry.subscribe(network);
    registry.subscribe(other);
    assertTrue(registry.isSubscribed(network));
    registry.unsubscribe(network);
    assertFalse(registry.isSubscribed(network));
    assertFalse(registry.isIdle());
    registry.clear();
    assertTrue(registry.isIdle());
  }

  @Test
  void unsubscribingSomethingNeverSubscribedIsIgnored() {
    registry.unsubscribe(network);
    assertTrue(registry.isIdle());
  }

  @Test
  void aNetworkThatLeavesWhileBeingToldStillLeavesTheOthersTold() {
    doAnswer(
            told -> {
              registry.unsubscribe(network);
              return null;
            })
        .when(network)
        .containerRemoved(any());
    registry.subscribe(network);
    registry.subscribe(other);

    registry.containerRemoved(OVERWORLD, POS);

    assertFalse(registry.isSubscribed(network));
    verify(other).containerRemoved(new StorageOrigin(OVERWORLD, POS));
  }

  @Test
  void anEventWithNoWorldOrPositionIsIgnoredRatherThanDelivered() {
    registry.subscribe(network);
    registry.containerRemoved(null, POS);
    registry.containerRemoved(OVERWORLD, null);
    registry.chunkUnloaded(null, CHUNK);
    registry.chunkUnloaded(OVERWORLD, null);
    registry.chunkLoaded(null, CHUNK);
    registry.chunkLoaded(OVERWORLD, null);
    registry.containerPlaced(null, CHUNK);
    registry.containerPlaced(OVERWORLD, null);
    verifyNoInteractions(network);
  }

  @Test
  void subscribingNothingIsRejected() {
    assertThrows(NullPointerException.class, () -> registry.subscribe(null));
  }
}
