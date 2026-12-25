package com.grahambartley.totalstorage.index;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.grahambartley.totalstorage.storage.StorageOrigin;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class NetworkIndexBuilderTest {
  private static final Comparator<NetworkIndexEntry<String>> BY_NAME =
      NetworkIndexEntry.byKey(Function.identity());
  private static final StorageOrigin FIRST = TestOrigins.at(0);
  private static final StorageOrigin SECOND = TestOrigins.at(1);
  private static final StorageOrigin THIRD = TestOrigins.at(2);

  @Test
  void identicalVariantsInDifferentContainersAggregateIntoOneEntry() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("cobblestone", 64L, FIRST)
            .add("cobblestone", 128L, SECOND)
            .add("cobblestone", 108L, THIRD)
            .build(BY_NAME);

    assertEquals(1, index.variantCount());
    assertEquals(300L, index.countOf("cobblestone"));
  }

  @Test
  void repeatedSlotsInOneContainerAggregateWithoutRepeatingTheOrigin() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("cobblestone", 64L, FIRST)
            .add("cobblestone", 64L, FIRST)
            .build(BY_NAME);

    NetworkIndexEntry<String> entry = index.entry("cobblestone").orElseThrow();
    assertEquals(128L, entry.totalCount());
    assertEquals(List.of(FIRST), entry.origins());
  }

  @Test
  void variantsThatDifferOnlyByComponentsStaySeparateEntries() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("diamond_sword", 1L, FIRST)
            .add("diamond_sword{sharpness=5}", 1L, FIRST)
            .build(BY_NAME);

    assertEquals(2, index.variantCount());
    assertEquals(1L, index.countOf("diamond_sword"));
    assertEquals(1L, index.countOf("diamond_sword{sharpness=5}"));
  }

  @Test
  void originsAreRecordedInTheOrderTheyWereFirstSeen() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("stone", 1L, SECOND)
            .add("stone", 1L, FIRST)
            .add("stone", 1L, SECOND)
            .build(BY_NAME);

    assertEquals(List.of(SECOND, FIRST), index.entry("stone").orElseThrow().origins());
  }

  @Test
  void anEmptyNetworkProducesAnEmptyIndex() {
    NetworkIndex<String> index = new NetworkIndexBuilder<String>().build(BY_NAME);

    assertTrue(index.isEmpty());
    assertEquals(0L, index.countOf("stone"));
  }

  @Test
  void aZeroAmountDoesNotCreateAnEntry() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>().add("stone", 0L, FIRST).build(BY_NAME);

    assertTrue(index.isEmpty());
  }

  @Test
  void aZeroAmountDoesNotAddAnOriginToAnExistingEntry() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("stone", 5L, FIRST)
            .add("stone", 0L, SECOND)
            .build(BY_NAME);

    assertEquals(List.of(FIRST), index.entry("stone").orElseThrow().origins());
  }

  @Test
  void countsSaturateRatherThanWrappingNegative() {
    NetworkIndex<String> index =
        new NetworkIndexBuilder<String>()
            .add("stone", Long.MAX_VALUE, FIRST)
            .add("stone", 64L, SECOND)
            .build(BY_NAME);

    assertEquals(Long.MAX_VALUE, index.countOf("stone"));
  }

  @ParameterizedTest
  @ValueSource(longs = {-1L, Long.MIN_VALUE})
  void aNegativeAmountIsRejected(long amount) {
    NetworkIndexBuilder<String> builder = new NetworkIndexBuilder<>();

    assertThrows(IllegalArgumentException.class, () -> builder.add("stone", amount, FIRST));
  }

  static Stream<Arguments> missingArguments() {
    return Stream.of(
        missing("variant", () -> new NetworkIndexBuilder<String>().add(null, 1L, FIRST)),
        missing("origin", () -> new NetworkIndexBuilder<String>().add("stone", 1L, null)),
        missing("ordering", () -> new NetworkIndexBuilder<String>().build(null)));
  }

  private static Arguments missing(String argument, Executable call) {
    return Arguments.of(argument, call);
  }

  @ParameterizedTest(name = "no {0}")
  @MethodSource("missingArguments")
  void aMissingArgumentIsRefused(String argument, Executable call) {
    assertThrows(NullPointerException.class, call);
  }
}
